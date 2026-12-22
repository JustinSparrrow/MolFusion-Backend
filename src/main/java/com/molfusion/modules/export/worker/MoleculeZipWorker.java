package com.molfusion.modules.export.worker;

import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.api.MoleculeExportSource;
import com.molfusion.modules.export.task.ExportTaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class MoleculeZipWorker extends BaseZipWorker<MoleculeData> {

    private final MoleculeExportSource moleculeSource;
    private final Path exportStorageDir;
    private final String publicBaseUrl;

    public MoleculeZipWorker(ExportTaskRepository tasks,
                             MoleculeExportSource moleculeSource,
                             @Value("${app.export.storage-dir}") String exportStorageDir,
                             @Value("${app.export.public-base-url:http://localhost:9090/media/exports}") String publicBaseUrl,
                             @Value("${app.export.expire-hours:24}") long expireHours) {
        super(tasks, Duration.ofHours(expireHours));
        this.moleculeSource = moleculeSource;
        this.exportStorageDir = Path.of(exportStorageDir);
        this.publicBaseUrl = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
    }

    @Override
    protected List<MoleculeData> fetchEntityData(List<Long> entityIds) {
        List<Long> ids = entityIds.stream().distinct().toList();
        List<MoleculeData> rows = moleculeSource.findArchiveRows(ids);
        if (rows.size() != ids.size()) {
            throw new IllegalArgumentException("有 " + (ids.size() - rows.size()) + " 个分子 ID 不存在，请核对后重试");
        }
        return rows;
    }

    @Override
    protected void discardArchive(String ticketId) {
        try {
            Files.deleteIfExists(exportStorageDir.resolve(ticketId + ".zip.part"));
            Files.deleteIfExists(exportStorageDir.resolve(ticketId + ".zip"));
        } catch (IOException failure) {
            log.error("删除失败任务归档时出错 {}", ticketId, failure);
        }
    }

    @Override
    protected ZipExportResult writeArchive(String ticketId, List<MoleculeData> rawData) {
        Path partial = exportStorageDir.resolve(ticketId + ".zip.part");
        try {
            Files.createDirectories(exportStorageDir);
            Path zipPath = exportStorageDir.resolve(ticketId + ".zip");

            try (ZipOutputStream zipOut = new ZipOutputStream(Files.newOutputStream(partial), StandardCharsets.UTF_8)) {
                writeMetadata(zipOut, rawData);
                writeStructureIndex(zipOut, rawData);
            }

            long fileSize = Files.size(partial);
            // 状态领取成功后，原子替换上次中断遗留的同票据文件。
            Files.move(partial, zipPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return new ZipExportResult(publicBaseUrl + "/" + ticketId + ".zip", fileSize);
        } catch (Exception e) {
            try {
                Files.deleteIfExists(partial);
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw new IllegalStateException("生成分子 ZIP 导出文件失败: " + e.getMessage(), e);
        }
    }

    private void writeMetadata(ZipOutputStream zipOut, List<MoleculeData> molecules) throws Exception {
        zipOut.putNextEntry(new ZipEntry("molecules.csv"));
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(zipOut, StandardCharsets.UTF_8));
        writer.write("id,molid,oldMolid,smiles,standardInchiKey,molWt,chemblId,pubchemCid,sourceDb");
        writer.newLine();
        for (MoleculeData molecule : molecules) {
            writer.write(csv(molecule.getId()));
            writer.write(",");
            writer.write(csv(molecule.getMolid()));
            writer.write(",");
            writer.write(csv(molecule.getOldMolid()));
            writer.write(",");
            writer.write(csv(molecule.getSmiles()));
            writer.write(",");
            writer.write(csv(molecule.getStandardInchiKey()));
            writer.write(",");
            writer.write(csv(molecule.getMolWt()));
            writer.write(",");
            writer.write(csv(molecule.getChemblId()));
            writer.write(",");
            writer.write(csv(molecule.getPubchemCid()));
            writer.write(",");
            writer.write(csv(molecule.getSourceDb()));
            writer.newLine();
        }
        writer.flush();
        zipOut.closeEntry();
    }

    private void writeStructureIndex(ZipOutputStream zipOut, List<MoleculeData> molecules) throws Exception {
        zipOut.putNextEntry(new ZipEntry("structure-3d-urls.txt"));
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(zipOut, StandardCharsets.UTF_8));
        for (MoleculeData molecule : molecules) {
            if (molecule.getStructure3d() != null && !molecule.getStructure3d().isBlank()) {
                writer.write(molecule.getId() + "\t" + molecule.getStructure3d());
                writer.newLine();
            }
        }
        writer.flush();
        zipOut.closeEntry();
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
