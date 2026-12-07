package com.coder.imagine.module.system.api.dept;

import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.common.util.object.BeanUtils;
import com.coder.imagine.module.system.api.dept.dto.DeptRespDTO;
import com.coder.imagine.module.system.dal.dataobject.dept.DeptDO;
import com.coder.imagine.module.system.service.dept.DeptService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import java.util.Collection;
import java.util.List;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;

@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class DeptApiImpl implements DeptApi {

    @Resource
    private DeptService deptService;

    @Override
    public CommonResult<DeptRespDTO> getDept(Long id) {
        DeptDO dept = deptService.getDept(id);
        return success(BeanUtils.toBean(dept, DeptRespDTO.class));
    }

    @Override
    public CommonResult<List<DeptRespDTO>> getDeptList(Collection<Long> ids) {
        List<DeptDO> depts = deptService.getDeptList(ids);
        return success(BeanUtils.toBean(depts, DeptRespDTO.class));
    }

    @Override
    public CommonResult<Boolean> validateDeptList(Collection<Long> ids) {
        deptService.validateDeptList(ids);
        return success(true);
    }

    @Override
    public CommonResult<List<DeptRespDTO>> getChildDeptList(Long id) {
        List<DeptDO> depts = deptService.getChildDeptList(id);
        return success(BeanUtils.toBean(depts, DeptRespDTO.class));
    }

    @Override
    public CommonResult<List<DeptRespDTO>> getChildDeptList(Collection<Long> ids) {
        List<DeptDO> depts = deptService.getChildDeptList(ids);
        return success(BeanUtils.toBean(depts, DeptRespDTO.class));
    }

    @Override
    public CommonResult<List<DeptRespDTO>> getParentDeptList(Long id) {
        List<DeptDO> depts = deptService.getParentDeptList(id);
        return success(BeanUtils.toBean(depts, DeptRespDTO.class));
    }

}
