package com.justword.content.config;

import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

/**
 * Elasticsearch 配置 (兼容 Elasticsearch 7.x)
 */
@Configuration
@EnableElasticsearchRepositories(basePackages = "com.justword.content.elasticsearch")
public class ElasticsearchConfig {

    @Value("${spring.elasticsearch.uris:http://192.168.197.167:9200}")
    private String elasticsearchUris;

    @Bean(name = "restHighLevelClient")
    @Primary
    public RestHighLevelClient restHighLevelClient() {
        String[] uris = elasticsearchUris.split(",");
        HttpHost[] hosts = new HttpHost[uris.length];
        for (int i = 0; i < uris.length; i++) {
            String uri = uris[i].trim();
            if (uri.startsWith("http://")) {
                uri = uri.substring(7);
            } else if (uri.startsWith("https://")) {
                uri = uri.substring(8);
            }
            String[] parts = uri.split(":");
            String host = parts[0];
            int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 9200;
            hosts[i] = new HttpHost(host, port, "http");
        }
        return new RestHighLevelClient(RestClient.builder(hosts));
    }

    @Bean(name = "elasticsearchTemplate")
    @Primary
    public ElasticsearchOperations elasticsearchTemplate(RestHighLevelClient restHighLevelClient) {
        return new ElasticsearchRestTemplate(restHighLevelClient);
    }
}
