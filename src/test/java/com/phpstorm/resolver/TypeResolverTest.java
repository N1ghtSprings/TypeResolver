package com.phpstorm.resolver;

import com.phpstorm.api.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TypeResolverTest {

    private TypeResolver resolver;
    private TypeFactory  factory;
    private MockPhpVariable variable;
    private MockPhpDocBlock docBlock;

    private static class MockPhpType implements PhpType {
        private final String name;
        MockPhpType(String name) { this.name = name; }
        public String getName() { return name; }
    }

    private static class MockUnionType extends MockPhpType implements UnionType {
        private final List<PhpType> types;
        MockUnionType(List<PhpType> types) {
            super(types.stream().map(PhpType::getName).reduce((a, b) -> a + "|" + b).orElse(""));
            this.types = types;
        }
        public List<PhpType> getTypes() { return types; }
    }

    private static class MockDocTag implements DocTag {
        private final String value;
        MockDocTag(String value) { this.value = value; }
        public String getValue() { return value; }
    }

    private static class MockPhpDocBlock implements PhpDocBlock {
        java.util.Map<String, List<DocTag>> tags = new java.util.HashMap<>();
        public List<DocTag> getTagsByName(String tagName) {
            return tags.getOrDefault(tagName, List.of());
        }
    }

    private static class MockPhpVariable implements PhpVariable {
        PhpDocBlock docBlock;
        String name;
        public PhpDocBlock getDocBlock() { return docBlock; }
        public String getName() { return name; }
    }

    @BeforeEach
    void setUp() {
        factory = new TypeFactory() {
            public PhpType createType(String typeName) { return new MockPhpType(typeName); }
            public PhpType createUnionType(List<PhpType> types) { return new MockUnionType(types); }
        };
        variable = new MockPhpVariable();
        docBlock = new MockPhpDocBlock();

        variable.docBlock = docBlock;
        resolver = new TypeResolver(factory);
    }

    private DocTag tag(String value) {
        return new MockDocTag(value);
    }

    @Test void noDocBlock_returnsMixed() {
        variable.docBlock = null;
        assertEquals("mixed", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void noVarTags_returnsMixed() {
        docBlock.tags.put("@var", List.of());
        assertEquals("mixed", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void standardType_noVariableName() {
        variable.name = "$user";
        docBlock.tags.put("@var", List.of(tag("User")));
        assertEquals("User", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void unionType_returnsUnion() {
        variable.name = "$id";
        docBlock.tags.put("@var", List.of(tag("string|int")));

        PhpType result = resolver.inferTypeFromDoc(variable);
        assertInstanceOf(UnionType.class, result);
        assertEquals(List.of("string", "int"),
            ((UnionType) result).getTypes().stream().map(PhpType::getName).toList());
    }

    @Test void namedTag_matchingVariable() {
        variable.name = "$log";
        docBlock.tags.put("@var", List.of(tag("Logger $log")));
        assertEquals("Logger", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void namedTag_mismatch_returnsMixed() {
        variable.name = "$guest";
        docBlock.tags.put("@var", List.of(tag("Admin $adm")));
        assertEquals("mixed", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void multipleTags_picksCorrectOne() {
        variable.name = "$name";
        docBlock.tags.put("@var", List.of(
            tag("int $id"), tag("string $name")
        ));
        assertEquals("string", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void blankTagValue_isSkipped() {
        variable.name = "$x";
        docBlock.tags.put("@var", List.of(tag("  ")));
        assertEquals("mixed", resolver.inferTypeFromDoc(variable).getName());
    }

    @Test void tripleUnionType() {
        variable.name = "$val";
        docBlock.tags.put("@var", List.of(tag("string|int|null")));

        PhpType result = resolver.inferTypeFromDoc(variable);
        assertInstanceOf(UnionType.class, result);
        assertEquals(List.of("string", "int", "null"),
            ((UnionType) result).getTypes().stream().map(PhpType::getName).toList());
    }
}