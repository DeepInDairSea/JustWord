package com.justword.user.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.pagehelper.PageInfo;
import com.justword.common.dto.ContentDTO;
import com.justword.common.result.Result;
import com.justword.feign.ContentFeign;
import com.justword.user.entity.vo.ContentVO;
import com.justword.user.service.IUserContentService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserContentServiceImpl implements IUserContentService {
    @Autowired
    private ContentFeign contentFeign;

    @Override
    public Result<PageInfo<ContentVO>> listUserContents(Long userId, Integer page, Integer size) {
        //openfeign远程查询
        Result<Page<ContentDTO>> pageInfoResult;
        try {
             pageInfoResult = contentFeign.selectByUserId(String.valueOf(userId), page, size);
        }catch (Exception e){
            throw e;
        }
        List<ContentDTO> contentsDto = pageInfoResult.getData().getRecords();

        long total = pageInfoResult.getData().getTotal();
        if (total == 0) return null;

        ArrayList<ContentVO> contentsList = new ArrayList<>();
        for (ContentDTO content : contentsDto) {
            ContentVO contentVO = ContentVO.from(content);
            BeanUtils.copyProperties(content, contentVO);
            contentsList.add(contentVO);
        }
        PageInfo<ContentVO> pageInfo = new PageInfo<>(contentsList);
        pageInfo.setTotal(total);
        return Result.success(pageInfo);
    }

    @Override
    public Result<Page<ContentDTO>> getUserContents(Long userId, Integer page, Integer size, String keyword) {
        try {
            return contentFeign.getUserContentListByUserId(userId, page, size, keyword);
        } catch (Exception e) {
            throw new RuntimeException("查询用户发布内容失败", e);
        }
    }

    @Override
    public Result<Page<ContentDTO>> getUserFavoriteContents(Long userId, Integer page, Integer size, String keyword) {
        try {
            return contentFeign.getUserFavoriteContents(userId, page, size, keyword);
        } catch (Exception e) {
            throw new RuntimeException("查询用户收藏内容失败", e);
        }
    }

    @Override
    public Result<Page<ContentDTO>> getUserLikeContents(Long userId, Integer page, Integer size, String keyword) {
        try {
            return contentFeign.getUserLikeContents(userId, page, size, keyword);
        } catch (Exception e) {
            throw new RuntimeException("查询用户点赞内容失败", e);
        }
    }
}
