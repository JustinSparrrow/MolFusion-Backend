package com.molfusion.modules.asset.search;

import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.vo.BacteriaVO;
import com.molfusion.modules.asset.vo.MoleculeVO;
import com.molfusion.modules.asset.vo.TargetVO;
import com.molfusion.modules.asset.vo.VirusVO;
import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import com.molfusion.modules.asset.persistence.po.TargetPO;
import com.molfusion.modules.asset.persistence.po.VirusPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
abstract class AssetConverter {

    @Value("${app.media-base-url}")
    private String mediaBaseUrl;

    // 分子
    @Mapping(target = "structure2d", qualifiedByName = "mediaUrl")
    @Mapping(target = "structure3d", qualifiedByName = "mediaUrl")
    @Mapping(target = "targets", ignore = true)
    @Mapping(target = "viruses", ignore = true)
    @Mapping(target = "bacteria", ignore = true)
    public abstract MoleculeVO toMoleculeVO(MoleculeData data);
    public abstract List<MoleculeVO> toMoleculeVOList(List<MoleculeData> rows);

    // 靶点
    @Mapping(target = "structure3d", qualifiedByName = "mediaUrl")
    @Mapping(target = "relatedMoleculeCount", ignore = true)
    @Mapping(target = "molecules", ignore = true)
    public abstract TargetVO toTargetVO(TargetPO po);
    public abstract List<TargetVO> toTargetVOList(List<TargetPO> poList);

    // 病毒
    @Mapping(target = "relatedMoleculeCount", ignore = true)
    @Mapping(target = "molecules", ignore = true)
    public abstract VirusVO toVirusVO(VirusPO po);
    public abstract List<VirusVO> toVirusVOList(List<VirusPO> poList);

    // 细菌
    @Mapping(target = "relatedMoleculeCount", ignore = true)
    @Mapping(target = "molecules", ignore = true)
    public abstract BacteriaVO toBacteriaVO(BacteriaPO po);
    public abstract List<BacteriaVO> toBacteriaVOList(List<BacteriaPO> poList);

    // 仅显式标记的媒体字段转换，避免改写名称、编号等普通字符串。
    @Named("mediaUrl")
    public String resolveMediaUrl(String path) {
        if (!StringUtils.hasText(path)) return null;
        String value = path.trim();
        String relative = value.startsWith("/") ? value.substring(1) : value;
        if (relative.startsWith("media/")) {
            relative = relative.substring("media/".length());
        } else if (!relative.startsWith("targets/")) {
            return value;
        }
        return mediaBaseUrl + (mediaBaseUrl.endsWith("/") ? "" : "/") + relative;
    }
}
