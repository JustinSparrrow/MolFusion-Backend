package com.molfusion.modules.asset.visualization;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.asset.query.MoleculeQueries;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.OutputStream;

/**
 * 3D 模型流转用例：按分子主键定位结构地址并校验，再委托 {@link ModelStore} 流式透传。
 * <p>本类不缓存、不持有文件句柄；本地/远端读取、白名单与大小上限均归 ModelStore。</p>
 */
@Service
class ModelStreamService {

    private final MoleculeQueries molecules;
    private final ModelStore modelStore;

    public ModelStreamService(MoleculeQueries molecules, ModelStore modelStore) {
        this.molecules = molecules;
        this.modelStore = modelStore;
    }

    public void stream3DModel(Long moleculeId, OutputStream output) {
        String location = molecules.structureLocation(moleculeId);
        if (!StringUtils.hasText(location)) {
            throw new BusinessException(404, "该分子暂无 3D 结构文件");
        }
        modelStore.copyTo(location.trim(), output);
    }
}
