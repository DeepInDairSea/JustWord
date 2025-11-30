package com.justword.content.elasticsearch;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

/**
 * Elasticsearch 内容搜索 Repository
 */
@Repository
public interface ContentSearchRepository extends ElasticsearchRepository<ContentDocument, Long> {

    /**
     * 根据文本内容搜索（使用 match 查询）
     */
    Page<ContentDocument> findByTextContaining(String text, Pageable pageable);
}
