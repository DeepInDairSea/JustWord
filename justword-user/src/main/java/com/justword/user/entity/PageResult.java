package com.justword.user.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor(staticName = "of")
//@AllArgsConstructor
@NoArgsConstructor
public class PageResult<T> {
    private List<T> records;
    private long total;
    private int size;
    private int current;
//
//    public static <T> PageResult<T> of(List<T> records, long total, int size, int current) {
//        return new PageResult<>(records, total, size, current);
//    }
}
