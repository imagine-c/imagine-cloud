package com.coder.imagine.module.ai.service.supportchat;

import com.coder.imagine.framework.common.util.json.JsonUtils;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.module.ai.service.supportchat.SupportChatInfraClient.DataSource;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 根据问题中点名的数据库和固定查询的业务范围，在当前用户已获准的连接中选择。 */
@Service
public class SupportChatQueryService {

    // “从数据库里查”属于通用表达；只有明显在指定某个库的语句才阻止自动选择。
    private static final Pattern GENERIC_SOURCE = Pattern.compile("(?:^|从|在|使用|通过|查询|访问|读取|查看|连接到|到)\\s*"
            + "(?:(?:当前|现有|可用|默认|合适|对应|相应|相关)的?\\s*)?(?:数据库连接|数据库|数据源|业务库)"
            + "(?=里|中|的|查|看|获取|读取|\\s|[，,。？?]|$)");
    private static final Pattern EXPLICIT_SOURCE = Pattern.compile("来源\\s*[0-9]+|(?:库名|数据库|数据源|连接名|环境名|\\b(?:db|database|schema|connection)\\b)"
            + "(?:名称)?\\s*[:：=]\\s*[“「『《【\"']?\\s*[^\\s\\x00“「『《【\"']"
            + "|(?:从|在|使用|通过|切换到|连接到|库名|数据库|数据源|环境|连接)\\s*[“「『《【\"']\\s*[^\\s\\x00]"
            + "|[“「『《【\"'][^”」』》】\"'\\x00]+[”」』》】\"']\\s*(?:库|环境|里|中)"
            + "|[“「『《【\"'][^”」』》】\"'\\x00]*(?:库|数据源|环境)[”」』》】\"']"
            + "|[\\p{L}\\d_-]+(?:库|数据源|环境)\\s*(?:中|里|的|查|看)"
            + "|(?:在|从|使用|通过|切换到|连接到|和|与|及|或|、)\\s*[\\p{L}\\d_-]+(?:库|数据源|环境)(?=\\s|[，,。？?]|$)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SOURCE_SUFFIX = Pattern.compile("(?:数据库|数据源|环境|连接|库)$");

    // 只把不含新业务对象或库名的简短选择作为续问；具体的新提问从当前轮重新选库。
    private static final Pattern FOLLOW_UP = Pattern.compile(
            "(?:那就|我想看|我要|只看|只要|查看|看|查)?(?:全部(?:的)?(?:信息)?|所有(?:的)?(?:信息)?|都要|都看|两个都要|两者都要|两种都要|"
                    + "总数|数量|明细|详情|列表|明细和总数|总数和明细|一共多少(?:条)?|有多少(?:条)?)(?:吧|呢)?[\\s。！!？?]*");
    private static final Pattern SOURCE_REPLY = Pattern.compile(
            "(?:(?:那就|就)?(?:用|选|选择|使用|改用|换成|切换到|从|在))?\\s*[“「\\\"']?\\s*\\x00\\s*[”」\\\"']?"
                    + "(?:数据库|数据源|连接|库)?(?:里|中)?(?:吧|即可)?[\\s。！!？?]*");
    private static final Pattern TECHNICAL_NAME = Pattern.compile("(?<![a-z0-9_])[a-z][a-z0-9]*(?:_[a-z0-9]+)+(?![a-z0-9_])");
    private static final Pattern FIELD_PREFIX = Pattern.compile("(?:字段(?:名)?|列名|按|根据)\\s*[:：=]?\\s*[`\"']?\\s*$");
    private static final Pattern FIELD_SUFFIX = Pattern.compile("^\\s*[`\"']?\\s*(?:字段|列名|排序|升序|降序)");

    @Resource
    private SupportChatInfraClient infra;
    @Resource
    private ObjectMapper objectMapper;

    /** 个人资料和站内信按固定范围授权，自定义业务记录按目录中的具体名称授权。 */
    public enum Query {
        PROFILE("my_profile", "查询本人账号、昵称和所属部门。", 1),
        NOTIFICATIONS("my_notifications", "查询本人最近十条站内信的发送人、内容摘要、时间和已读状态。", 2),
        UNREAD_COUNT("my_unread_notification_count", "查询本人全部未读站内信的数量。", 2),
        BUSINESS_RECORDS("my_business_records", "查询本人创建的授权业务记录。list 取最近十条，count 取总数，overview 同时取总数及最近十条。", 0);

        public static final List<String> BUSINESS_OPERATIONS = List.of("list", "count", "overview");

        private final String toolName;
        private final String description;
        private final int scope;

        Query(String toolName, String description, int scope) {
            this.toolName = toolName;
            this.description = description;
            this.scope = scope;
        }

        public static Query find(String toolName) {
            for (Query query : values()) {
                if (query.toolName.equals(toolName)) {
                    return query;
                }
            }
            return null;
        }

        public static List<Map<String, Object>> definitions(List<String> businessScopes) {
            Map<String, Object> sourceName = Map.of("type", List.of("string", "null"), "description",
                    "优先填写目录中的来源代号。用户主动指定旧连接名时也可填原文。表名、业务对象不填在这里；没有明确来源可传 null。");
            List<Map<String, Object>> tools = new ArrayList<>();
            for (Query query : values()) {
                Map<String, Object> properties = new LinkedHashMap<>();
                properties.put("sourceName", sourceName);
                if (query == BUSINESS_RECORDS) {
                    // 只向当前用户公布已授权的范围，缺少业务授权时不注册此工具。
                    if (businessScopes.isEmpty()) {
                        continue;
                    }
                    properties.put("businessScope", Map.of("type", "string", "enum", businessScopes,
                            "description", "从授权目录选与用户业务对象相符的原始名称。技术表名也可以代表业务对象，例如 crm_customer 表示 CRM 客户；明确的续问可沿用刚才的业务对象。"));
                    properties.put("operation", Map.of("type", "string", "enum", BUSINESS_OPERATIONS,
                            "description", "一般查询默认 list，只问总条数用 count。“全部的”“全部的信息”“两个都要”或“全部的客户信息”用 overview，同时给总数和最近十条。"));
                }
                Map<String, Object> schema = Map.of("type", "object", "properties", properties,
                        "required", List.copyOf(properties.keySet()), "additionalProperties", false);
                tools.add(Map.of("name", query.toolName, "description", query.description, "inputSchema", schema));
            }
            return tools;
        }

        boolean supports(DataSource source) {
            if (this == BUSINESS_RECORDS) {
                return !source.getBusinessScopes().isEmpty();
            }
            return source.getScope() == scope || source.getScope() == 3;
        }
    }

    /** 提供当前用户可用的候选目录。内部 name 用于识别真实名称，对外选择使用稳定的 alias。 */
    public Mono<Map<String, Object>> listTools(HttpServletRequest request, LoginUser user) {
        return infra.list(infra.authorization(request, user)).map(sources -> {
            List<String> businessScopes = sources.stream().flatMap(source -> source.getBusinessScopes().stream())
                    .distinct().toList();
            List<Map<String, Object>> candidates = sources.stream().map(source -> Map.<String, Object>of(
                    "name", source.getName(), "alias", sourceAlias(source),
                    "queryScopeDescription", Objects.toString(source.getQueryScopeDescription(), ""),
                    "businessScopes", source.getBusinessScopes(),
                    "tools", Arrays.stream(Query.values()).filter(query -> query.supports(source))
                            .map(query -> query.toolName).toList())).toList();
            // schema 名仅供本服务在流式输出时过滤，与发给模型的候选目录分开存放。
            List<String> databaseNames = sources.stream().map(DataSource::getDatabaseName)
                    .filter(StringUtils::hasText).distinct().toList();
            return Map.of("tools", Query.definitions(businessScopes),
                    "_meta", Map.of("candidates", candidates, "databaseNames", databaseNames));
        });
    }

    public Mono<String> execute(Query query, String question, List<String> recentQuestions, String sourceName,
                                String businessScope, String operation, HttpServletRequest request, LoginUser user) {
        HttpHeaders headers = infra.authorization(request, user);
        return infra.list(headers).flatMap(sources -> {
            // 执行时重新读取授权，按目录里的原始范围名匹配，不能仅凭模型的推荐选择数据源。
            List<DataSource> eligible = sources.stream().filter(query::supports)
                    .filter(source -> query != Query.BUSINESS_RECORDS || source.getBusinessScopes().contains(businessScope))
                    .toList();
            if (eligible.isEmpty()) {
                return clarify("当前没有已授权且支持此查询的来源。", eligible);
            }
            // 先检查所有可见连接是否被点名，避免把点名但不支持的库替换成其它库。
            Map<String, List<DataSource>> sourcesByLabel = sources.stream().collect(Collectors.groupingBy(
                    source -> source.getName().trim().toLowerCase(Locale.ROOT)));
            // 将公开代号映射到同一个已授权连接，继续兼容用户主动输入的连接名。
            sources.forEach(source -> sourcesByLabel.put(sourceAlias(source), List.of(source)));
            Pattern sourceNames = registeredNames(sourcesByLabel.keySet().stream());
            Pattern scopeNames = registeredNames(sources.stream().flatMap(source -> source.getBusinessScopes().stream()));
            String current = question.strip().toLowerCase(Locale.ROOT);
            String sourceQuestion = current;
            String businessQuestion = current;
            boolean shortChoice = isShortChoice(current, sourceNames, scopeNames);
            if (shortChoice || isSourceReply(current, sourceNames)) {
                // 纯库名答复确定连接，业务对象仍可来自之前的问题；完整的新问题就是话题边界。
                String lastUserRequest = null;
                for (int i = recentQuestions.size() - 1; i >= 0; i--) {
                    String previous = recentQuestions.get(i).strip().toLowerCase(Locale.ROOT);
                    if (isShortChoice(previous, sourceNames, scopeNames)) {
                        continue;
                    }
                    if (lastUserRequest == null) {
                        lastUserRequest = previous;
                    }
                    if (!isSourceReply(previous, sourceNames)) {
                        businessQuestion = previous;
                        break;
                    }
                }
                if (shortChoice && lastUserRequest != null) {
                    sourceQuestion = lastUserRequest;
                }
            }
            Matcher names = sourceNames.matcher(sourceQuestion);
            boolean hasMention = false;
            Set<DataSource> mentioned = new LinkedHashSet<>(sources);
            while (names.find()) {
                hasMention = true;
                // 同时给出代号和旧名时必须指向同一连接，重复显示名可用唯一代号消歧。
                mentioned.retainAll(sourcesByLabel.get(names.group()));
            }
            if (hasMention && mentioned.size() != 1) {
                return clarify("无法唯一确定本次查询的来源，请回复一个候选来源代号。", eligible);
            }
            DataSource named = hasMention ? mentioned.iterator().next() : null;
            // 已登记的显示名先占位，防止“甲库和未知库”被误投到甲库。
            String withoutSourceNames = names.replaceAll("\u0000");
            String expectedTable = null;
            if (query == Query.BUSINESS_RECORDS) {
                // 问题直接写了已登记的表名或业务名时，不能被模型换成另一个已授权范围。
                String businessText = sourceNames.matcher(businessQuestion).replaceAll("\u0000");
                Set<String> mentionedScopes = scopeNames.matcher(businessText).results()
                        .map(match -> match.group()).collect(Collectors.toSet());
                if (!mentionedScopes.isEmpty() && !mentionedScopes.contains(businessScope.trim().toLowerCase(Locale.ROOT))) {
                    return clarify("查询范围与问题中指定的业务不一致，请确认要查询的业务名称。", eligible);
                }
                // 技术表名只用于最终一致性校验。连接显示名已剔除，明确写作字段或排序列的标识符也不算表名。
                Matcher identifiers = TECHNICAL_NAME.matcher(businessText);
                while (identifiers.find()) {
                    if (FIELD_PREFIX.matcher(businessText.substring(0, identifiers.start())).find()
                            || FIELD_SUFFIX.matcher(businessText.substring(identifiers.end())).find()) {
                        continue;
                    }
                    String identifier = identifiers.group();
                    if (expectedTable != null && !expectedTable.equals(identifier)) {
                        return clarify("问题中包含多个技术名称，请指明本次要查询的业务表。", eligible);
                    }
                    expectedTable = identifier;
                }
            }
            String remaining = GENERIC_SOURCE.matcher(withoutSourceNames).replaceAll(" ");
            String requested = sourceName == null ? null : sourceName.trim().toLowerCase(Locale.ROOT);
            String shortName = named == null ? null : SOURCE_SUFFIX.matcher(
                    named.getName().trim().toLowerCase(Locale.ROOT)).replaceFirst("");
            // 用户点名优先于模型建议；当模型还提取了未登记的其他名称时，仍请用户确认。
            boolean unknownHint = named != null && requested != null
                    && !sourcesByLabel.containsKey(requested) && !requested.equals(shortName);
            if (unknownHint || EXPLICIT_SOURCE.matcher(remaining).find()) {
                return clarify("无法匹配指定的来源，请回复一个候选来源代号。", eligible);
            }
            List<DataSource> choices = eligible;
            if (named != null || requested != null) {
                // 模型也可使用来源代号，但建议本身不能替代用户在多个同类来源中的选择。
                choices = named != null ? List.of(named) : sourcesByLabel.getOrDefault(requested, List.of());
                if (choices.isEmpty()) {
                    return clarify("无法匹配已授权的来源，请回复一个候选来源代号。", eligible);
                }
                if (choices.size() > 1) {
                    return clarify("指定名称对应多个来源，请回复一个候选来源代号。", eligible);
                }
                if (!eligible.contains(choices.get(0))) {
                    return clarify("指定来源未开放此项查询，请回复一个适用的来源代号。", eligible);
                }
                if (named == null && eligible.size() > 1) {
                    if (query == Query.BUSINESS_RECORDS) {
                        return clarify("多个来源支持此项业务，请回复一个候选来源代号。", eligible);
                    }
                    // 未点名时，空说明或重复说明无法区分多个连接，保留由用户确认的流程。
                    String description = choices.get(0).getQueryScopeDescription();
                    if (!StringUtils.hasText(description) || eligible.stream()
                            .filter(source -> description.trim().equalsIgnoreCase(Objects.toString(source.getQueryScopeDescription(), "").trim()))
                            .count() > 1) {
                        return clarify("多个来源的业务范围相同，请回复一个候选来源代号。", eligible);
                    }
                }
            } else if (choices.size() > 1) {
                return clarify("请选择一个可用来源，回复对应的代号。", eligible);
            } else if (query != Query.BUSINESS_RECORDS && StringUtils.hasText(choices.get(0).getQueryScopeDescription())) {
                // 已配置业务范围且模型未能匹配时请用户确认；旧连接没有说明时沿用唯一连接。
                return clarify("当前问题未能匹配该来源的业务范围，请确认要查询的来源代号。", eligible);
            }
            DataSource selected = choices.get(0);
            return infra.query(headers, selected.getId(), query.toolName, businessScope, operation, expectedTable)
                    .flatMap(raw -> Mono.fromCallable(() -> JsonUtils.toJsonString(Map.of("data", objectMapper.readTree(raw)))));
        });
    }

    private static boolean isShortChoice(String question, Pattern sources, Pattern scopes) {
        return FOLLOW_UP.matcher(question).matches() && !sources.matcher(question).find() && !scopes.matcher(question).find();
    }

    private static boolean isSourceReply(String question, Pattern sources) {
        return SOURCE_REPLY.matcher(sources.matcher(question).replaceAll("\u0000")).matches();
    }

    /** 同一处优先匹配较长的登记名，英文缩写须是完整词，避免将 prod 匹配到 production。 */
    private static Pattern registeredNames(Stream<String> registered) {
        String names = registered.map(name -> name.trim().toLowerCase(Locale.ROOT))
                .filter(name -> !name.isEmpty()).distinct().sorted(Comparator.comparingInt(String::length).reversed())
                .map(name -> (isAsciiWord(name.charAt(0)) ? "(?<![a-z0-9_])" : "") + Pattern.quote(name)
                        + (isAsciiWord(name.charAt(name.length() - 1)) ? "(?![a-z0-9_])" : ""))
                .collect(Collectors.joining("|"));
        return Pattern.compile(names.isEmpty() ? "(?!)" : names);
    }

    private static boolean isAsciiWord(char ch) {
        return ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9' || ch == '_';
    }

    private static String sourceAlias(DataSource source) {
        return "来源" + source.getId();
    }

    private static Mono<String> clarify(String message, List<DataSource> eligible) {
        List<String> aliases = eligible.stream().sorted(Comparator.comparing(DataSource::getId))
                .map(SupportChatQueryService::sourceAlias).distinct().toList();
        return Mono.just(JsonUtils.toJsonString(Map.of("message", message, "candidates", aliases)));
    }
}
