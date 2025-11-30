package com.justword.user.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.pagehelper.PageInfo;
import com.justword.common.dto.ContentDTO;
import com.justword.common.result.Result;
import com.justword.feign.ContentFeign;
import com.justword.feign.entity.Content;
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
//        PageHelper.startPage(page, size);
//        PageInfo<Object> objectPageInfo = new PageInfo<>();
//        Page<ContentVO> voPage = new Page<>(page, size);
        //openfeign远程查询
        Result<Page<ContentDTO>> pageInfoResult;
        try {
             pageInfoResult = contentFeign.selectByUserId(page, size);
        }catch (Exception e){
            throw e;
        }
        List<ContentDTO> contentsDto = pageInfoResult.getData().getRecords();

        long total = pageInfoResult.getData().getTotal();
        if (total == 0) return null;

//        BeanUtils.copyProperties(list, voPage);
//        voPage.setCurrent(page);
//        voPage.setSize(size);
//        voPage.setTotal(list.size());
        ArrayList<ContentVO> contentsList = new ArrayList<>();
        for (ContentDTO content : contentsDto) {
            ContentVO contentVO = ContentVO.from(content);
            BeanUtils.copyProperties(content, contentVO);
            contentsList.add(contentVO);
        }
        //
        PageInfo<ContentVO> pageInfo = new PageInfo<>(contentsList);
        pageInfo.setTotal(total);
        return Result.success(pageInfo);
    }
}
