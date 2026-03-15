package com.phpstorm.api;

import java.util.List;

public interface PhpDocBlock {
    List<DocTag> getTagsByName(String tagName);
}