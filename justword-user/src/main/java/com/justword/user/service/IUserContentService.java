package com.justword.user.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.pagehelper.PageInfo;
import com.justword.common.dto.ContentDTO;
import com.justword.common.result.Result;
import com.justword.user.entity.PageResult;
import com.justword.user.entity.vo.ContentVO;

public interface IUserContentService{
    Result<PageInfo<ContentVO>> listUserContents(Long userId, Integer page, Integer size);
    
    Result<Page<ContentDTO>> getUserContents(Long userId, Integer page, Integer size, String keyword);
    
    Result<Page<ContentDTO>> getUserFavoriteContents(Long userId, Integer page, Integer size, String keyword);
    
    Result<Page<ContentDTO>> getUserLikeContents(Long userId, Integer page, Integer size, String keyword);
}
