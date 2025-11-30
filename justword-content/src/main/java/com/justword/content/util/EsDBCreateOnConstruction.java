package com.justword.content.util;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.justword.content.elasticsearch.ContentDocument;
import com.justword.content.entity.Content;
import com.justword.content.service.ContentSearchService;
import com.justword.content.service.impl.ContentServiceImpl;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.client.ElasticsearchClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class EsDBCreateOnConstruction {
    @Autowired
    private ContentServiceImpl contentService;
//    @Autowired
//    private ElasticsearchOperations elasticsearchOperations;

    @Autowired
    private ContentSearchService contentSearchService;

    //服务启动时，使数据库的内容更新到ES中
    //使用 @PostConstruct 注解的方法会在对象创建并完成依赖注入后自动调用。
    //@BeforeEach 是 JUnit 5（Java 单元测试框架）中的一个注解，用于标记在每个测试方法执行之前都要运行的方法。
//    @PostConstruct
    //尝试发送请求同步数据库
    public void initializeEsDatabase() {
        //1、取出数据库内容
        List<Content> list =
                contentService.list(new LambdaQueryWrapper<Content>().isNotNull(Content::getText));
        if (ObjectUtils.isEmpty(list) || list.size() == 0) {
            return;
        }
        try{
            //2、循环写入es
//            for (Content content : list) {
//                //3、使用cursor生成的service类,转换为doc、保存到es中
//                contentSearchService.saveContent(content);
//            }
            contentSearchService.saveContents(list);
        }catch (Exception e){
            log.error("content-service初始化异常、推送到ES异常：\t"+e.getMessage());
        }
    }

}
