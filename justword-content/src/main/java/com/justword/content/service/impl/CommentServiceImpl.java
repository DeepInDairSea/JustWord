package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.content.entity.Comment;
import com.justword.content.entity.Content;
import com.justword.content.mapper.CommentMapper;
import com.justword.content.mapper.ContentMapper;
import com.justword.content.service.ICommentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论服务实现类
 */
@Slf4j
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements ICommentService {
    
    @Autowired
    private CommentMapper commentMapper;
    
    @Autowired
    private ContentMapper contentMapper;
    
    @Override
    @Transactional
    public Comment addComment(Long userId, Long contentId, String text, Long parentId) {
        if (!StringUtils.hasText(text)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评论内容不能为空");
        }
        
        // 检查内容是否存在
        Content content = contentMapper.selectById(contentId);
        if (content == null) {
            throw new BusinessException(ResultCode.CONTENT_NOT_FOUND);
        }
        
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setContentId(contentId);
        comment.setText(text.trim());
        comment.setParentId(parentId);
        comment.setLikeCount(0);
        comment.setCreateTime(LocalDateTime.now());
        comment.setUpdateTime(LocalDateTime.now());
        
        commentMapper.insert(comment);
        
        // 异步更新Content的commentCount（只更新commentCount字段，不更新其他字段）
        // 使用增量更新，避免更新所有字段
        contentMapper.incrementCommentCount(contentId, 1);
        
        log.info("用户 {} 对内容 {} 添加评论，评论ID: {}", userId, contentId, comment.getId());
        return comment;
    }
    
    @Override
    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评论不存在");
        }
        
        // 只能删除自己的评论
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的评论");
        }
        
        commentMapper.deleteById(commentId);
        
        // 异步更新Content的commentCount（只更新commentCount字段，不更新其他字段）
        // 使用增量更新，避免更新所有字段
        contentMapper.incrementCommentCount(comment.getContentId(), -1);
        
        log.info("用户 {} 删除评论 {}", userId, commentId);
    }
    
    @Override
    public Page<Comment> getCommentsByContentId(Long contentId, Integer page, Integer size) {
        // 详情页使用热点排序
        return getHotCommentsByContentId(contentId, page, size);
    }
    
    @Override
    public List<Comment> getLatestComments(Long contentId, Integer limit) {
        // 首页使用热点评论
        return getHotComments(contentId, limit);
    }
    
    @Override
    public List<Comment> getHotComments(Long contentId, Integer count) {
        if (count == null || count <= 0) {
            count = 2; // 默认2条
        }
        
        // 使用自定义SQL查询热点评论
        return commentMapper.selectHotComments(contentId, count);
    }
    
    @Override
    public Page<Comment> getHotCommentsByContentId(Long contentId, Integer page, Integer size) {
        // 先查询总数
        LambdaQueryWrapper<Comment> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.eq(Comment::getContentId, contentId)
                   .isNull(Comment::getParentId);
        int total = commentMapper.selectCount(countWrapper).intValue();
        
        // 使用自定义SQL查询热点评论，然后手动分页
        // 先获取足够多的评论（用于分页）
        int limit = (page - 1) * size + size; // 获取到当前页所需的所有评论
        List<Comment> allHotComments = commentMapper.selectHotComments(contentId, limit);
        
        // 手动分页
        int start = (page - 1) * size;
        int end = Math.min(start + size, allHotComments.size());
        
        List<Comment> pageComments = start < allHotComments.size() 
            ? allHotComments.subList(start, end) 
            : new java.util.ArrayList<>();
        
        Page<Comment> pageObj = new Page<>(page, size, total);
        pageObj.setRecords(pageComments);
        
        return pageObj;
    }
    
    @Override
    public List<Comment> getRepliesByParentId(Long parentId, Integer size) {
        if (size == null || size <= 0) {
            size = 2; // 默认2条
        }
        
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getParentId, parentId)
               .orderByAsc(Comment::getCreateTime) // 回复按时间正序
               .last("LIMIT " + size);
        
        return commentMapper.selectList(wrapper);
    }
    
    @Override
    public Page<Comment> getRepliesByParentIdPage(Long parentId, Integer page, Integer size) {
        Page<Comment> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getParentId, parentId)
               .orderByAsc(Comment::getCreateTime); // 回复按时间正序
        
        return commentMapper.selectPage(pageObj, wrapper);
    }
    
    @Override
    @Transactional
    public void likeComment(Long userId, Long commentId) {
        // TODO: 实现评论点赞功能，需要创建comment_like表
        // 这里先简单实现，后续可以添加点赞表
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评论不存在");
        }
        
        // 临时实现：直接增加点赞数（实际应该检查是否已点赞）
        comment.setLikeCount((comment.getLikeCount() == null ? 0 : comment.getLikeCount()) + 1);
        commentMapper.updateById(comment);
        
        log.info("用户 {} 点赞评论 {}", userId, commentId);
    }
    
    @Override
    @Transactional
    public void unlikeComment(Long userId, Long commentId) {
        // TODO: 实现取消点赞功能
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评论不存在");
        }
        
        // 临时实现：直接减少点赞数
        comment.setLikeCount(Math.max(0, (comment.getLikeCount() == null ? 0 : comment.getLikeCount()) - 1));
        commentMapper.updateById(comment);
        
        log.info("用户 {} 取消点赞评论 {}", userId, commentId);
    }
    
    @Override
    public Map<Long, Boolean> batchCheckLiked(Long userId, List<Long> commentIds) {
        // TODO: 实现批量检查点赞状态
        // 临时返回全部false
        Map<Long, Boolean> result = new HashMap<>();
        commentIds.forEach(id -> result.put(id, false));
        return result;
    }
    
    @Override
    public Integer getCommentCount(Long contentId) {
        // 优先从Content实体获取（已缓存）
        Content content = contentMapper.selectById(contentId);
        if (content != null && content.getCommentCount() != null) {
            return content.getCommentCount();
        }
        
        // 如果Content中没有，则从comment表查询
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getContentId, contentId);
        Integer count = commentMapper.selectCount(wrapper).intValue();
        
        // 同步更新到Content实体（如果存在）
        if (content != null) {
            content.setCommentCount(count);
            contentMapper.updateById(content);
        }
        
        return count;
    }
    
    @Override
    public Map<Long, Integer> batchGetCommentCount(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return new HashMap<>();
        }
        
        Map<Long, Integer> result = new HashMap<>();
        
        // 批量查询Content实体获取commentCount
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.in(Content::getId, contentIds);
        List<Content> contents = contentMapper.selectList(contentWrapper);
        Map<Long, Content> contentMap = new HashMap<>();
        if (contents != null) {
            contents.forEach(content -> contentMap.put(content.getId(), content));
        }
        
        // 对于每个contentId，优先使用Content中的commentCount
        for (Long contentId : contentIds) {
            Content content = contentMap.get(contentId);
            if (content != null && content.getCommentCount() != null) {
                result.put(contentId, content.getCommentCount());
            } else {
                // 如果Content中没有，则从comment表查询
                Integer count = getCommentCount(contentId);
                result.put(contentId, count);
            }
        }
        
        return result;
    }
}

