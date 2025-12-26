package com.justword.content.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.justword.content.entity.Comment;

import java.util.List;
import java.util.Map;

/**
 * 评论服务接口
 */
public interface ICommentService {
    
    /**
     * 添加评论
     * @param userId 用户ID
     * @param contentId 内容ID
     * @param text 评论内容
     * @param parentId 父评论ID（可选，用于回复）
     * @return 评论对象
     */
    Comment addComment(Long userId, Long contentId, String text, Long parentId);
    
    /**
     * 删除评论
     * @param userId 用户ID
     * @param commentId 评论ID
     */
    void deleteComment(Long userId, Long commentId);
    
    /**
     * 获取内容的评论列表
     * @param contentId 内容ID
     * @param page 页码
     * @param size 每页大小
     * @return 评论分页列表
     */
    Page<Comment> getCommentsByContentId(Long contentId, Integer page, Integer size);
    
    /**
     * 获取内容的最新评论（用于首页预览）
     * @param contentId 内容ID
     * @param limit 返回数量，默认2条
     * @return 最新评论列表
     */
    List<Comment> getLatestComments(Long contentId, Integer limit);
    
    /**
     * 获取内容的热点评论（用于首页预览）
     * 排序规则：score = likeCount * 3 + (子评论数) * 7
     * @param contentId 内容ID
     * @param count 返回数量，默认2条
     * @return 热点评论列表
     */
    List<Comment> getHotComments(Long contentId, Integer count);
    
    /**
     * 获取内容的热点评论（分页，用于详情页）
     * 排序规则：score = likeCount * 3 + (子评论数) * 7
     * @param contentId 内容ID
     * @param page 页码
     * @param size 每页大小
     * @return 热点评论分页列表
     */
    Page<Comment> getHotCommentsByContentId(Long contentId, Integer page, Integer size);
    
    /**
     * 获取评论的回复列表（前N条，用于详情页）
     * @param parentId 父评论ID
     * @param size 返回数量，默认2条
     * @return 回复列表
     */
    List<Comment> getRepliesByParentId(Long parentId, Integer size);
    
    /**
     * 获取评论的回复列表（分页）
     * @param parentId 父评论ID
     * @param page 页码
     * @param size 每页大小
     * @return 回复分页列表
     */
    Page<Comment> getRepliesByParentIdPage(Long parentId, Integer page, Integer size);
    
    /**
     * 点赞评论
     * @param userId 用户ID
     * @param commentId 评论ID
     */
    void likeComment(Long userId, Long commentId);
    
    /**
     * 取消点赞评论
     * @param userId 用户ID
     * @param commentId 评论ID
     */
    void unlikeComment(Long userId, Long commentId);
    
    /**
     * 批量检查评论点赞状态
     * @param userId 用户ID
     * @param commentIds 评论ID列表
     * @return 评论ID -> 是否点赞的映射
     */
    Map<Long, Boolean> batchCheckLiked(Long userId, List<Long> commentIds);
    
    /**
     * 获取评论数量
     * @param contentId 内容ID
     * @return 评论数量
     */
    Integer getCommentCount(Long contentId);
    
    /**
     * 批量获取评论数量
     * @param contentIds 内容ID列表
     * @return 内容ID -> 评论数量的映射
     */
    Map<Long, Integer> batchGetCommentCount(List<Long> contentIds);
}

