package com.justword.user.service;

import com.github.pagehelper.PageInfo;
import com.justword.common.result.Result;
import com.justword.user.entity.PageResult;
import com.justword.user.entity.vo.ContentVO;

public interface IUserContentService{
    Result<PageInfo<ContentVO>> listUserContents(Long userId, Integer page, Integer size);
}
