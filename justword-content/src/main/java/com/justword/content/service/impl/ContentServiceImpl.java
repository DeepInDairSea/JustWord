package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.dto.ContentDTO;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.content.entity.Content;
import com.justword.content.entity.UserContent;
import com.justword.content.entity.Comment;
import com.justword.content.mapper.ContentMapper;
import com.justword.content.mapper.FavoriteMapper;
import com.justword.content.mapper.CommentMapper;
import com.justword.content.service.ContentSearchService;
import com.justword.content.service.IContentService;
import com.justword.content.service.ILikeService;
import com.justword.content.service.IFavoriteService;
import com.justword.content.entity.constants.RabbitMqConstantsInterface;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ContentServiceImpl extends ServiceImpl<ContentMapper,Content> implements IContentService {
    @Autowired
    private ContentMapper contentMapper;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private ContentSearchService contentSearchService;
    @Autowired(required = false)
    private ILikeService likeService;
    @Autowired(required = false)
    private IFavoriteService favoriteService;
    
    @Autowired(required = false)
    private FavoriteMapper favoriteMapper;
    
    @Autowired(required = false)
    private CommentMapper commentMapper;

    /**
     * 创建内容
     */
    @Transactional(rollbackFor = Exception.class)
    public Content createContent(Long userId, String text) {
        Content content = new Content();
        content.setUserId(userId);
        content.setText(text);
        content.setLikeCount(0);
        content.setViewCount(0);
        content.setCreateTime(LocalDateTime.now());
        content.setUpdateTime(LocalDateTime.now());

        contentMapper.insert(content);
        
        // 异步同步到 ES
        syncSearchIndex(content);
        
        // 通过 RabbitMQ 异步更新用户的发布内容统计（增量更新）
        sendStatisticsIncrementMessage(userId, "CONTENT_COUNT", 1);

//        ContentDTO contentDTO = new ContentDTO();
//        BeanUtils.copyProperties(content, contentDTO);
        return content;
    }
    
    /**
     * 发送统计增量更新消息到 RabbitMQ
     */
    private void sendStatisticsIncrementMessage(Long userId, String updateType, Integer increment) {
        if (userId == null) {
            return;
        }
        
        try {
            // 构造消息
            java.util.Map<String, Object> message = new java.util.HashMap<>();
            message.put("userId", userId);
            message.put("updateType", updateType);
            message.put("increment", increment);
            
            // 发送到 RabbitMQ
            rabbitTemplate.convertAndSend(
                "statistics_increment_exchange",
                "statistics_increment_routing_key",
                message
            );
            
            log.debug("发送统计增量更新消息，userId={}, type={}, increment={}", userId, updateType, increment);
        } catch (Exception e) {
            log.warn("发送统计增量更新消息失败，userId={}, type={}, increment={}, error={}", 
                userId, updateType, increment, e.getMessage());
        }
    }

    /**
     * 分页查询内容列表
     */
    public Page<ContentDTO> getContentList(int page, int size, String keyword, String startDate, String endDate, String sortBy, String sortOrder) {
        // 如果有搜索关键词，使用 ES 搜索（ES 搜索不支持日期筛选，需要在结果中过滤）
        if (StringUtils.hasText(keyword)) {
            try {
                ContentSearchService.SearchResult searchResult = contentSearchService.search(keyword, page, size);
                // 如果有日期筛选，过滤结果
                if (StringUtils.hasText(startDate) || StringUtils.hasText(endDate)) {
                    List<Content> filteredContents = searchResult.getContents().stream()
                            .filter(content -> {
                                if (content.getCreateTime() == null) return false;
                                LocalDateTime createTime = content.getCreateTime();
                                if (StringUtils.hasText(startDate)) {
                                    LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
                                    if (createTime.isBefore(start)) return false;
                                }
                                if (StringUtils.hasText(endDate)) {
                                    LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");
                                    if (createTime.isAfter(end)) return false;
                                }
                                return true;
                            })
                            .collect(Collectors.toList());
                    
                    // 重新分页
                    int startIdx = (page - 1) * size;
                    int endIdx = Math.min(startIdx + size, filteredContents.size());
                    List<Content> pagedContents = startIdx < filteredContents.size() 
                            ? filteredContents.subList(startIdx, endIdx) 
                            : new java.util.ArrayList<>();
                    
                    Page<ContentDTO> dtoPage = new Page<>(page, size, filteredContents.size());
                    List<ContentDTO> dtoList = pagedContents.stream()
                            .map(content -> {
                                ContentDTO dto = new ContentDTO();
                                BeanUtils.copyProperties(content, dto);
                                return dto;
                            })
                            .collect(Collectors.toList());
                    dtoPage.setRecords(dtoList);
                    return dtoPage;
                }
                return convertSearchResult(searchResult, page, size);
            } catch (Exception e) {
                log.warn("Elasticsearch 搜索失败，降级为数据库查询，keyword=" + keyword + ", error=" + e.getMessage());
            }
        }
        
        // 没有关键词或 ES 搜索失败，使用数据库查询
        Page<Content> pageParam = new Page<>(page, size);
        pageParam.setCurrent(page);
        pageParam.setSize(size);

        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        
        // 日期筛选
        if (StringUtils.hasText(startDate)) {
            LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
            contentWrapper.ge(Content::getCreateTime, start);
        }
        if (StringUtils.hasText(endDate)) {
            LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");
            contentWrapper.le(Content::getCreateTime, end);
        }
        
        // 排序
        if (StringUtils.hasText(sortBy)) {
            boolean isAsc = "ASC".equalsIgnoreCase(sortOrder);
            switch (sortBy.toLowerCase()) {
                case "createtime":
                    if (isAsc) {
                        contentWrapper.orderByAsc(Content::getCreateTime);
                    } else {
                        contentWrapper.orderByDesc(Content::getCreateTime);
                    }
                    break;
                case "viewcount":
                    if (isAsc) {
                        contentWrapper.orderByAsc(Content::getViewCount);
                    } else {
                        contentWrapper.orderByDesc(Content::getViewCount);
                    }
                    break;
                case "likecount":
                    if (isAsc) {
                        contentWrapper.orderByAsc(Content::getLikeCount);
                    } else {
                        contentWrapper.orderByDesc(Content::getLikeCount);
                    }
                    break;
                default:
                    contentWrapper.orderByDesc(Content::getCreateTime);
            }
        } else {
            contentWrapper.orderByDesc(Content::getCreateTime);
        }

        Page<Content> contentPage = contentMapper.selectPage(pageParam, contentWrapper);

        // 异步为本次返回的内容增加浏览量
        if (contentPage.getRecords() != null && !contentPage.getRecords().isEmpty()) {
            contentPage.getRecords().forEach(content ->
                    rabbitTemplate.convertAndSend(
                            RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                            RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                            content.getId()
                    )
            );
        }

        // 转换为 DTO
        Page<ContentDTO> dtoPage = new Page<>(page, size, contentPage.getTotal());
        List<ContentDTO> dtoList = contentPage.getRecords().stream()
                .map(content -> {
                    ContentDTO dto = new ContentDTO();
                    BeanUtils.copyProperties(content, dto);
                    return dto;
                })
                .collect(Collectors.toList());
        dtoPage.setRecords(dtoList);

        return dtoPage;
    }
    
    /**
     * 获取用户内容列表（支持搜索）
     */
    public Page<ContentDTO> getUserContentList(Long userId, int page, int size, String keyword) {
        // 如果有搜索关键词，使用 ES 搜索，直接按 userId 过滤（性能更好）
        if (StringUtils.hasText(keyword) && contentSearchService != null) {
            try {
                // 直接使用 userId 在 ES 中查询，无需先查数据库获取ID列表
                ContentSearchService.SearchResult searchResult = contentSearchService.search(keyword, page, size, null, userId);
                return convertSearchResult(searchResult, page, size);
            } catch (Exception e) {
                log.warn("Elasticsearch 搜索失败，降级为数据库查询，keyword=" + keyword + ", error=" + e.getMessage());
            }
        }
        
        // 没有关键词或 ES 搜索失败，使用数据库查询
        Page<Content> pageParam = new Page<>(page, size);
        pageParam.setCurrent(page);
        pageParam.setSize(size);
        
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.eq(Content::getUserId, userId)
                     .orderByDesc(Content::getCreateTime);
        Page<Content> contentPage = contentMapper.selectPage(pageParam, contentWrapper);
        
        // 批量更新浏览量（优化：使用批量更新而不是逐个发送消息）
        if (contentPage.getRecords() != null && !contentPage.getRecords().isEmpty()) {
            List<Long> contentIds = contentPage.getRecords().stream()
                    .map(Content::getId)
                    .collect(Collectors.toList());
            
            try {
                contentMapper.batchIncrementViewCount(contentIds);
            } catch (Exception e) {
                log.warn("批量更新浏览量失败，降级为单个更新: {}", e.getMessage());
                // 降级为单个更新
                contentPage.getRecords().forEach(content ->
                        rabbitTemplate.convertAndSend(
                                RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                                RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                                content.getId()
                        )
                );
            }
        }
        
        // 转换为 DTO
        Page<ContentDTO> dtoPage = new Page<>(page, size, contentPage.getTotal());
        List<ContentDTO> dtoList = contentPage.getRecords().stream()
                .map(content -> {
                    ContentDTO dto = new ContentDTO();
                    BeanUtils.copyProperties(content, dto);
                    return dto;
                })
                .collect(Collectors.toList());
        dtoPage.setRecords(dtoList);

        return dtoPage;
    }
    
    /**
     * 将 ES 搜索结果转换为 DTO 分页对象
     */
    private Page<ContentDTO> convertSearchResult(ContentSearchService.SearchResult searchResult, int page, int size) {
        Page<ContentDTO> dtoPage = new Page<>(page, size, searchResult.getTotal());
        List<ContentDTO> dtoList = searchResult.getContents().stream()
                .map(content -> {
                    ContentDTO dto = new ContentDTO();
                    BeanUtils.copyProperties(content, dto);
                    return dto;
                })
                .collect(Collectors.toList());
        dtoPage.setRecords(dtoList);
        return dtoPage;
    }

    /**
     * 根据ID获取内容详情
     */
    public ContentDTO getContentById(Long id) {
        Content content = contentMapper.selectById(id);
        if (content == null) {
            throw new BusinessException(ResultCode.CONTENT_NOT_FOUND);
        }

        // 异步增加浏览量
        rabbitTemplate.convertAndSend(
                RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                id
        );

        ContentDTO contentDTO = new ContentDTO();
        BeanUtils.copyProperties(content, contentDTO);
        return contentDTO;
    }

    /**
     * 更新内容
     */
    @Transactional(rollbackFor = Exception.class)
    public ContentDTO updateContent(Long id, Long userId, String text) {
        Content content = contentMapper.selectById(id);
        if (content == null) {
            throw new BusinessException(ResultCode.CONTENT_NOT_FOUND);
        }

        if (!content.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        content.setText(text);
        content.setUpdateTime(LocalDateTime.now());
        contentMapper.updateById(content);
        
        // 异步同步到 ES
        syncSearchIndex(content);

        ContentDTO contentDTO = new ContentDTO();
        BeanUtils.copyProperties(content, contentDTO);
        return contentDTO;
    }

    /**
     * 删除内容
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteContent(Long id, Long userId) {
        Content content = contentMapper.selectById(id);
        if (content == null) {
            throw new BusinessException(ResultCode.CONTENT_NOT_FOUND);
        }

        if (!content.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        // 级联删除：删除相关的点赞记录
        if (likeService != null) {
            likeService.deleteByContentId(id);
        }
        
        // 级联删除：删除相关的收藏记录
        if (favoriteService != null) {
            favoriteService.deleteByContentId(id);
        }

        // 最后删除内容本身
        contentMapper.deleteById(id);
        
        // 异步从 ES 删除
        removeFromSearchIndex(id);
    }

    /**
     * 增加浏览量（由消息队列异步处理）
     */
    @Transactional(rollbackFor = Exception.class)
    public void incrementViewCount(Long id) {
        Content content = contentMapper.selectById(id);
        if (content != null) {
            content.setViewCount(content.getViewCount() + 1);
            contentMapper.updateById(content);
            
            // 异步同步到 ES
            syncSearchIndex(content);
        }
    }
    
    /**
     * 批量增加浏览量（优化性能，减少数据库操作）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchIncrementViewCount(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return;
        }
        
        // 批量更新浏览量（使用 SQL 批量更新，性能更好）
        contentMapper.batchIncrementViewCount(contentIds);
        
        // 异步批量同步到 ES（可选，如果不需要实时同步可以注释掉）
        if (contentSearchService != null) {
            contentIds.forEach(contentId ->
                    rabbitTemplate.convertAndSend(
                            RabbitMqConstantsInterface.ES_SYNC_EXCHANGE_NAME,
                            RabbitMqConstantsInterface.ES_SYNC_ROUTING_KEY,
                            contentId
                    )
            );
        }
    }
    
    /**
     * 级联删除用户的所有内容及相关数据（点赞、收藏）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cascadeDeleteByUserId(Long userId) {
        // 1. 查询该用户的所有内容ID
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.eq(Content::getUserId, userId);
        List<Content> userContents = contentMapper.selectList(contentWrapper);
        List<Long> contentIds = userContents.stream()
                .map(Content::getId)
                .collect(Collectors.toList());
        
        // 2. 删除这些内容的所有点赞记录
        if (!contentIds.isEmpty() && likeService != null) {
            for (Long contentId : contentIds) {
                likeService.deleteByContentId(contentId);
            }
        }
        
        // 3. 删除这些内容的所有收藏记录
        if (!contentIds.isEmpty() && favoriteService != null) {
            for (Long contentId : contentIds) {
                favoriteService.deleteByContentId(contentId);
            }
        }
        
        // 4. 删除用户的所有点赞记录（用户作为点赞者）
        if (likeService != null) {
            likeService.deleteByUserId(userId);
        }
        
        // 5. 删除用户的所有收藏记录（用户作为收藏者）
        if (favoriteService != null) {
            favoriteService.deleteByUserId(userId);
        }
        
        // 6. 最后删除用户的所有内容
        contentMapper.delete(contentWrapper);
        
        // 7. 异步从 ES 删除这些内容
        if (!contentIds.isEmpty()) {
            contentIds.forEach(this::removeFromSearchIndex);
        }
    }

    /**
     * 异步同步内容到 ES（通过 RabbitMQ）
     */
    private void syncSearchIndex(Content content) {
        if (content != null && content.getId() != null) {
            try {
                rabbitTemplate.convertAndSend(
                        RabbitMqConstantsInterface.ES_SYNC_EXCHANGE_NAME,
                        RabbitMqConstantsInterface.ES_SYNC_ROUTING_KEY,
                        content.getId()
                );
            } catch (Exception e) {
                log.warn("发送 ES 同步消息失败，contentId=" + content.getId() + ", error=" + e.getMessage());
            }
        }
    }

    /**
     * 异步从 ES 删除内容（通过 RabbitMQ）
     */
    private void removeFromSearchIndex(Long contentId) {
        if (contentId != null) {
            try {
                rabbitTemplate.convertAndSend(
                        RabbitMqConstantsInterface.ES_DELETE_EXCHANGE_NAME,
                        RabbitMqConstantsInterface.ES_DELETE_ROUTING_KEY,
                        contentId
                );
            } catch (Exception e) {
                log.warn("发送 ES 删除消息失败，contentId=" + contentId + ", error=" + e.getMessage());
            }
        }
    }
    
    /**
     * 统计用户发布的内容数量
     */
    @Override
    public Long countByUserId(Long userId) {
        LambdaQueryWrapper<Content> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Content::getUserId, userId);
        return contentMapper.selectCount(queryWrapper).longValue();
    }
    
    /**
     * 统计用户获得的总点赞数
     */
    @Override
    public Long sumLikeCountByUserId(Long userId) {
        LambdaQueryWrapper<Content> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Content::getUserId, userId);
        queryWrapper.select(Content::getLikeCount);
        List<Content> contents = contentMapper.selectList(queryWrapper);
        return contents.stream()
                .mapToLong(content -> content.getLikeCount() != null ? content.getLikeCount().longValue() : 0L)
                .sum();
    }
    
    /**
     * 统计用户获得的总浏览量
     */
    @Override
    public Long sumViewCountByUserId(Long userId) {
        LambdaQueryWrapper<Content> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Content::getUserId, userId);
        queryWrapper.select(Content::getViewCount);
        List<Content> contents = contentMapper.selectList(queryWrapper);
        return contents.stream()
                .mapToLong(content -> content.getViewCount() != null ? content.getViewCount().longValue() : 0L)
                .sum();
    }
    
    /**
     * 统计用户内容被收藏的总数
     * 查询该用户发布的所有内容，统计这些内容被收藏的总次数
     */
    @Override
    public Long sumFavoriteCountByUserId(Long userId) {
        // 1. 先查询该用户发布的所有内容ID
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.eq(Content::getUserId, userId);
        contentWrapper.select(Content::getId);
        List<Content> userContents = contentMapper.selectList(contentWrapper);
        
        if (userContents == null || userContents.isEmpty()) {
            return 0L;
        }
        
        List<Long> contentIds = userContents.stream()
                .map(Content::getId)
                .collect(java.util.stream.Collectors.toList());
        
        // 2. 统计这些内容被收藏的总次数
        if (favoriteMapper == null) {
            log.warn("FavoriteMapper 未注入，无法统计收藏数");
            return 0L;
        }
        
        LambdaQueryWrapper<UserContent> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.in(UserContent::getContentId, contentIds);
        return favoriteMapper.selectCount(favoriteWrapper).longValue();
    }
    
    /**
     * 统计用户内容收到的评论总数
     * 查询该用户发布的所有内容，统计这些内容收到的评论总数
     */
    @Override
    public Long sumCommentCountByUserId(Long userId) {
        // 1. 先查询该用户发布的所有内容ID
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.eq(Content::getUserId, userId);
        contentWrapper.select(Content::getId);
        List<Content> userContents = contentMapper.selectList(contentWrapper);
        
        if (userContents == null || userContents.isEmpty()) {
            return 0L;
        }
        
        List<Long> contentIds = userContents.stream()
                .map(Content::getId)
                .collect(java.util.stream.Collectors.toList());
        
        // 2. 统计这些内容收到的评论总数
        if (commentMapper == null) {
            log.warn("CommentMapper 未注入，无法统计评论数");
            return 0L;
        }
        
        LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
        commentWrapper.in(Comment::getContentId, contentIds);
        return commentMapper.selectCount(commentWrapper).longValue();
    }
}
