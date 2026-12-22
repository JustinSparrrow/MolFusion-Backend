package com.molfusion.modules.export.strategy;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.api.MoleculeExportSource;
import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;
import lombok.RequiredArgsConstructor;
import org.apache.fesod.sheet.FesodSheet;
import org.springframework.stereotype.Service;

import java.util.List;

@Service("excelExportStrategy")
@RequiredArgsConstructor
class ExcelExportStrategy implements ExportStrategy {

    private final MoleculeExportSource moleculeSource;

    @Override
    public ExportResult.Workbook execute(ExportRequest taskDTO) {
        if (taskDTO.getSingleId() == null) throw new BusinessException(400, "Excel导出必须提供单实体ID");

        MoleculeData molecule = moleculeSource.findDetail(taskDTO.getSingleId());
        if (molecule == null) throw new BusinessException(404, "找不到该实体数据");

        String label = molecule.getMolid() != null ? molecule.getMolid() : String.valueOf(molecule.getId());
        return new ExportResult.Workbook(label + "_详情.xlsx", out ->
                FesodSheet.write(out, MoleculeData.class).sheet("实体详情").doWrite(List.of(molecule)));
    }
}
