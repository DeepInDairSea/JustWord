package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.content.entity.Comment;
import com.justword.content.mapper.CommentMapper;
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
    
    @Override
    @Transactional
    public Comment addComment(Long userId, Long contentId, String text, Long parentId) {
        if (!StringUtils.hasText(text)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评论内容不能为空");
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
        log.info("用户 {} 删除评论 {}", userId, commentId);
    }
    
    @Override
    public Page<Comment> getCommentsByContentId(Long contentId, Integer page, Integer size) {
        Page<Comment> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getContentId, contentId)
               .isNull(Comment::getParentId) // 只获取顶级评论
               .orderByDesc(Comment::getCreateTime);
        
        return commentMapper.selectPage(pageObj, wrapper);
    }
    
    @Override
    public List<Comment> getLatestComments(Long contentId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 2; // 默认2条
        }
        
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getContentId, contentId)
               .isNull(Comment::getParentId) // 只获取顶级评论
               .orderByDesc(Comment::getCreateTime)
               .last("LIMIT " + limit);
        
        return commentMapper.selectList(wrapper);
    }
    
    @Override
    public Page<Comment> getRepliesByParentId(Long parentId, Integer page, Integer size) {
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
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getContentId, contentId);
        return commentMapper.selectCount(wrapper).intValue();
    }
    
    @Override
    public Map<Long, Integer> batchGetCommentCount(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return new HashMap<>();
        }
        
        Map<Long, Integer> result = new HashMap<>();
        contentIds.forEach(contentId -> {
            Integer count = getCommentCount(contentId);
            result.put(contentId, count);
        });
        
        return result;
    }
}

