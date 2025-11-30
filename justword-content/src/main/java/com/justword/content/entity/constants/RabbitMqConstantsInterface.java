package com.justword.content.entity.constants;

public interface RabbitMqConstantsInterface {
    String VIEW_LIKE_COUNT_QUEUE = "view_like_count_queue";
    String VIEW_LIKE_EXCHANGE_NAME = "view_like_exchange";
    String VIEW_LIKE_ROUTING_KEY = "view_like_routing_key";

    String VIEW_FAVORITE_COUNT_QUEUE = "view_favorite_count_queue";
    String VIEW_FAVORITE_EXCHANGE_NAME = "view_favorite_exchange";
    String VIEW_FAVORITE_ROUTING_KEY = "view_favorite_routing_key";

    // Elasticsearch 同步相关
    String ES_SYNC_QUEUE = "es_sync_queue";
    String ES_SYNC_EXCHANGE_NAME = "es_sync_exchange";
    String ES_SYNC_ROUTING_KEY = "es_sync_routing_key";

    // Elasticsearch 删除相关
    String ES_DELETE_QUEUE = "es_delete_queue";
    String ES_DELETE_EXCHANGE_NAME = "es_delete_exchange";
    String ES_DELETE_ROUTING_KEY = "es_delete_routing_key";
}
