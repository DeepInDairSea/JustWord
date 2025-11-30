package com.justword.content.service;

import com.justword.content.entity.Content;
import com.justword.content.elasticsearch.ContentDocument;
import com.justword.content.mapper.ContentMapper;
import com.rabbitmq.tools.json.JSONUtil;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.admin.indices.create.CreateIndexRequest;
import org.elasticsearch.action.admin.indices.create.CreateIndexResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import java.util.HashMap;
import java.util.Map;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.elasticsearch.xcontent.XContentBuilder;
import org.elasticsearch.xcontent.XContentFactory;
import org.elasticsearch.xcontent.XContentType;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.data.elasticsearch.core.query.StringQuery;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.elasticsearch.index.query.QueryBuilders.matchQuery;
import static org.elasticsearch.index.query.QueryBuilders.boolQuery;
import static org.elasticsearch.index.query.QueryBuilders.termsQuery;
import static org.elasticsearch.index.query.QueryBuilders.termQuery;

/**
 * Elasticsearch 内容搜索服务
 * 使用 Spring Data Elasticsearch
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentSearchService {

    private static final String INDEX_NAME = "justword_content";
    private final ContentMapper contentMapper;
    private final ElasticsearchOperations elasticsearchOperations;
    
    @Autowired(required = false)
    private RestHighLevelClient restHighLevelClient;

    @PostConstruct
    public void initIndex() {
        try {
            IndexCoordinates indexCoordinates = IndexCoordinates.of(INDEX_NAME);
            var indexOps = elasticsearchOperations.indexOps(indexCoordinates);
            
            // 检查索引是否存在
            if (!indexOps.exists()) {
                // 使用 RestHighLevelClient 直接创建索引和 mapping（包含 analyzer）
                if (restHighLevelClient != null) {
                    CreateIndexRequest request = new CreateIndexRequest(INDEX_NAME);
                    
                    // 使用 XContentBuilder 构建 mapping（包含 IK 分词器配置）
                    try {
                        XContentBuilder mappingBuilder = XContentFactory.jsonBuilder()
                            .startObject()
                                .startObject("properties")
                                    .startObject("id")
                                        .field("type", "long")
                                    .endObject()
                                    .startObject("userId")
                                        .field("type", "long")
                                        .field("index", true)
                                    .endObject()
                                    .startObject("text")
                                        .field("type", "text")
                                        .field("analyzer", "ik_max_word")
                                        .field("search_analyzer", "ik_smart")
                                    .endObject()
                                    .startObject("likeCount")
                                        .field("type", "integer")
                                        .field("index", false)
                                    .endObject()
                                    .startObject("viewCount")
                                        .field("type", "integer")
                                        .field("index", false)
                                    .endObject()
                                    .startObject("createTime")
                                        .field("type", "date")
                                        .field("format", "yyyy-MM-dd'T'HH:mm:ss||yyyy-MM-dd'T'HH:mm:ss.SSS||yyyy-MM-dd")
                                        .field("index", false)
                                    .endObject()
                                    .startObject("updateTime")
                                        .field("type", "date")
                                        .field("format", "yyyy-MM-dd'T'HH:mm:ss||yyyy-MM-dd'T'HH:mm:ss.SSS||yyyy-MM-dd")
                                        .field("index", false)
                                    .endObject()
                                .endObject()
                            .endObject();
                        
                        // 将 XContentBuilder 转换为字符串，然后使用 mapping() 方法设置 mapping
                        String mappingJson = mappingBuilder.toString();
                        request.mapping(mappingJson, XContentType.JSON);
                    } catch (Exception e) {
                        log.error("构建 Elasticsearch mapping 失败", e);
                        throw new RuntimeException("构建 Elasticsearch mapping 失败", e);
                    }
                    
                    CreateIndexResponse response = restHighLevelClient.indices().create(request, RequestOptions.DEFAULT);
                    if (response.isAcknowledged()) {
                        log.info("Elasticsearch 索引 {} 创建成功，已配置 IK 分词器", INDEX_NAME);
                    } else {
                        log.warn("Elasticsearch 索引 {} 创建请求已发送，但未确认", INDEX_NAME);
                    }
                } else {
                    // 如果没有 RestHighLevelClient，回退到使用 Spring Data 方式
                    indexOps.create();
                    log.warn("Elasticsearch 索引 {} 已创建，但未配置 IK 分词器（需要手动配置）", INDEX_NAME);
                }
            } else {
                log.info("Elasticsearch 索引 {} 已存在", INDEX_NAME);
            }
        } catch (Exception e) {
            log.error("初始化 Elasticsearch 索引失败", e);
        }
    }

    /**
     * 同步内容到 ES（由 RabbitMQ 监听器调用）
     */
    public void saveContent(Content content) {
        if (content == null || content.getId() == null) {
            return;
        }
        
        try {
            ContentDocument document = convertToDocument(content);
            elasticsearchOperations.save(document);
            log.debug("内容 {} 已同步到 Elasticsearch", content.getId());
        } catch (Exception e) {
            log.error("同步内容到 Elasticsearch 失败, contentId={}", content.getId(), e);
        }
    }

    /**
     * 从数据库查询内容并同步到 ES（由 RabbitMQ 监听器调用）
     */
    public void saveContentFromDb(Long contentId) {
        if (contentId == null) {
            return;
        }
        Content content = contentMapper.selectById(contentId);
        if (content != null) {
            saveContent(content);
        } else {
            log.warn("尝试同步到 Elasticsearch 的内容不存在，contentId={}", contentId);
        }
    }

    /**
     * 批量同步内容到 ES
     */
    public void saveContents(List<Content> contents) {
        if (contents == null || contents.isEmpty()) {
            return;
        }
        try {
            List<ContentDocument> documents = contents.stream()
                    .map(this::convertToDocument)
                    .collect(Collectors.toList());
            elasticsearchOperations.save(documents);
            log.debug("批量同步 {} 条内容到 Elasticsearch", contents.size());
        } catch (Exception e) {
            log.error("批量同步内容到 Elasticsearch 失败", e);
        }
    }

    /**
     * 从 ES 删除内容（由 RabbitMQ 监听器调用）
     */
    public void deleteContent(Long contentId) {
        if (contentId == null) {
            return;
        }
        
        try {
            ContentDocument document = new ContentDocument();
            document.setId(contentId);
            elasticsearchOperations.delete(document);
            log.debug("内容 {} 已从 Elasticsearch 删除", contentId);
        } catch (Exception e) {
            log.error("从 Elasticsearch 删除内容失败, contentId={}", contentId, e);
        }
    }

    /**
     * 批量从 ES 删除内容
     */
    public void deleteContents(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return;
        }
        try {
            List<ContentDocument> documents = contentIds.stream()
                    .map(id -> {
                        ContentDocument doc = new ContentDocument();
                        doc.setId(id);
                        return doc;
                    })
                    .collect(Collectors.toList());
            elasticsearchOperations.delete(documents);
            log.debug("批量从 Elasticsearch 删除 {} 条内容", contentIds.size());
        } catch (Exception e) {
            log.error("批量从 Elasticsearch 删除内容失败", e);
        }
    }

    /**
     * 搜索内容
     * 使用 match 查询，只搜索 text 字段
     */
    public SearchResult search(String keyword, int page, int size) {
        return search(keyword, page, size, null, null);
    }
    
    /**
     * 在指定内容ID范围内搜索内容
     * @param keyword 搜索关键词
     * @param page 页码
     * @param size 每页大小
     * @param contentIds 内容ID列表，如果为null或空，则搜索所有内容
     * @return 搜索结果
     */
    public SearchResult search(String keyword, int page, int size, List<Long> contentIds) {
        return search(keyword, page, size, contentIds, null);
    }
    
    /**
     * 在指定内容ID范围内或按用户ID搜索内容
     * @param keyword 搜索关键词
     * @param page 页码
     * @param size 每页大小
     * @param contentIds 内容ID列表，如果为null或空，则搜索所有内容
     * @param userId 用户ID，如果指定，则只搜索该用户的内容
     * @return 搜索结果
     */
    public SearchResult search(String keyword, int page, int size, List<Long> contentIds, Long userId) {
        if (!StringUtils.hasText(keyword)) {
            return new SearchResult(new ArrayList<>(), 0);
        }

        try {
            // 构建查询：使用 NativeSearchQueryBuilder构造查询，查询时使用ik_smart分词器，按创建时间倒序
            HighlightBuilder.Field highlightField = new HighlightBuilder.Field("text");
            highlightField.preTags("<mark>");  // 高亮开始标签
            highlightField.postTags("</mark>"); // 高亮结束标签
            
            // 构建查询条件
            org.elasticsearch.index.query.QueryBuilder queryBuilder;
            
            if (userId != null) {
                // 如果指定了用户ID，使用 bool 查询：必须匹配关键词 AND 必须是该用户的内容
                queryBuilder = boolQuery()
                        .must(matchQuery("text", keyword).analyzer("ik_smart"))
                        .must(termQuery("userId", userId));
            } else if (contentIds != null && !contentIds.isEmpty()) {
                // 如果指定了内容ID范围，使用 bool 查询：必须匹配关键词 AND 必须在指定ID列表中
                queryBuilder = boolQuery()
                        .must(matchQuery("text", keyword).analyzer("ik_smart"))
                        .must(termsQuery("id", contentIds));
            } else {
                // 如果没有指定ID范围或用户ID，只匹配关键词
                queryBuilder = matchQuery("text", keyword).analyzer("ik_smart");
            }
            
            Query query = new NativeSearchQueryBuilder()
                    .withQuery(queryBuilder)
                    .withPageable(PageRequest.of(Math.max(page - 1, 0), Math.max(size, 1)))
                    .withSort(Sort.by(Sort.Direction.DESC, "createTime"))
                    .withHighlightFields(highlightField)
                    .build();

            org.springframework.data.elasticsearch.core.SearchHits<ContentDocument> searchHits = 
                    elasticsearchOperations.search(
                            query,
                            ContentDocument.class,
                            IndexCoordinates.of(INDEX_NAME)
                    );
            // 转换为 Content 列表，并提取高亮信息
            List<Content> contents = searchHits.getSearchHits().stream()
                    .map(hit -> {
                        Content content = convertToContent(hit.getContent());
                        // 提取高亮文本
                        List<String> highlightTexts = hit.getHighlightFields().get("text");
                        if (highlightTexts != null && !highlightTexts.isEmpty()) {
                            // 使用第一个高亮片段（ES 默认用 <em> 标签包裹）
                            content.setText(highlightTexts.get(0));
                        }
                        return content;
                    })
                    .collect(Collectors.toList());

            return new SearchResult(contents, searchHits.getTotalHits());
        } catch (Exception e) {
            log.error("Elasticsearch 搜索失败, keyword={}, contentIds={}, userId={}", keyword, contentIds, userId, e);
            return new SearchResult(new ArrayList<>(), 0);
        }
    }

    /**
     * Content 转换为 ContentDocument
     */
    private ContentDocument convertToDocument(Content content) {
        ContentDocument document = new ContentDocument();
        BeanUtils.copyProperties(content,document);
//        return ContentDocument.builder()
//                .id(content.getId())
//                .userId(content.getUserId())
//                .text(content.getText())
//                .likeCount(content.getLikeCount() != null ? content.getLikeCount() : 0)
//                .viewCount(content.getViewCount() != null ? content.getViewCount() : 0)
//                .createTime(content.getCreateTime())
//                .updateTime(content.getUpdateTime())
//                .build();
        return document;
    }

    /**
     * ContentDocument 转换为 Content
     */
    private Content convertToContent(ContentDocument document) {
        Content content = new Content();
        content.setId(document.getId());
        content.setUserId(document.getUserId());
        content.setText(document.getText());
        content.setLikeCount(document.getLikeCount());
        content.setViewCount(document.getViewCount());
        content.setCreateTime(document.getCreateTime());
        content.setUpdateTime(document.getUpdateTime());
        return content;
    }

    /**
     * 搜索结果
     */
    public static class SearchResult {
        private final List<Content> contents;
        private final long total;

        public SearchResult(List<Content> contents, long total) {
            this.contents = contents;
            this.total = total;
        }

        public List<Content> getContents() {
            return contents;
        }

        public long getTotal() {
            return total;
        }
    }
}
