package com.phpstorm.resolver;

import com.phpstorm.api.*;

import java.util.ArrayList;
import java.util.List;

public class TypeResolver {

    private final TypeFactory factory;

    public TypeResolver(TypeFactory factory) {
        this.factory = factory;
    }

    public PhpType inferTypeFromDoc(PhpVariable variable) {
        PhpType mixed = factory.createType("mixed");

        PhpDocBlock docBlock = variable.getDocBlock();
        if (docBlock == null) return mixed;

        List<DocTag> varTags = docBlock.getTagsByName("@var");
        if (varTags == null || varTags.isEmpty()) return mixed;

        String variableName = variable.getName();

        for (DocTag tag : varTags) {
            String value = tag.getValue();
            if (value == null || value.isBlank()) continue;

            String[] parts = value.trim().split("\\s+", 2);
            String typesPart;
            String tagVarName;

            if (parts.length == 2 && parts[1].startsWith("$")) {
                typesPart  = parts[0];
                tagVarName = parts[1];
            } else if (parts.length == 2 && parts[0].startsWith("$")) {
                typesPart  = parts[1];
                tagVarName = parts[0];
            } else {
                typesPart  = parts[0];
                tagVarName = null;
            }

            if (tagVarName != null && !tagVarName.equals(variableName)) continue;

            return resolveType(typesPart);
        }

        return mixed;
    }

    private PhpType resolveType(String typeExpression) {
        String[] typeNames = typeExpression.split("\\|");

        if (typeNames.length == 1) {
            return factory.createType(typeNames[0].trim());
        }

        List<PhpType> types = new ArrayList<>();
        for (String typeName : typeNames) {
            types.add(factory.createType(typeName.trim()));
        }
        return factory.createUnionType(types);
    }
}