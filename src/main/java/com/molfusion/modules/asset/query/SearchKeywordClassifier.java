package com.molfusion.modules.asset.query;

import java.util.regex.Pattern;

/** 识别检索关键词的路由规则，仅供搜索模块使用。 */
public final class SearchKeywordClassifier {
    private SearchKeywordClassifier() {}

    // Only route unambiguous IDs or simple atom chains exclusively to molecules.
    // Complex SMILES still participate in general search alongside ordinary text.
    private static final Pattern SIMPLE_CHAIN = Pattern.compile("(?:Cl|Br|[BCNOFPSI]){4,}");
    private static final Pattern MOLECULE_ID = Pattern.compile("(?:MOL(?:[A-Z]{3})?[0-9]{6}|CHEMBL[0-9]+)", Pattern.CASE_INSENSITIVE);
    // UniProt ID
    private static final Pattern UNIPROT_PATTERN = Pattern.compile("[OPQ][0-9][A-Z0-9]{3}[0-9]|[A-NR-Z][0-9](?:[A-Z][A-Z0-9]{2}[0-9]){1,2}", Pattern.CASE_INSENSITIVE);
    // InChIKey
    private static final Pattern INCHIKEY_PATTERN = Pattern.compile("[A-Z]{14}-[A-Z]{10}-[A-Z]", Pattern.CASE_INSENSITIVE);

    public enum EntityType { MOLECULE, TARGET, UNKNOWN }

    public static EntityType predictType(String keyword) {
        if (UNIPROT_PATTERN.matcher(keyword).matches()) {
            return EntityType.TARGET;
        }
        if (isMoleculeId(keyword) || SIMPLE_CHAIN.matcher(keyword).matches()) {
            return EntityType.MOLECULE;
        }
        return EntityType.UNKNOWN;
    }

    public static boolean isMoleculeId(String keyword) {
        return INCHIKEY_PATTERN.matcher(keyword).matches() || MOLECULE_ID.matcher(keyword).matches();
    }
}
