package com.phpstorm.api;

import java.util.List;

public interface UnionType extends PhpType {
    List<PhpType> getTypes();
}