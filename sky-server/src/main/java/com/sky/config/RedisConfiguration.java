package com.sky.config;


import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@Slf4j
public class RedisConfiguration {

    // 事务内的缓存删除推迟到提交成功后执行，回滚时保留原缓存。
    @Bean
    public RedisCacheManagerBuilderCustomizer transactionAwareCacheManager() {
        return builder -> builder.transactionAware();
    }

    @Bean
    public RedisTemplate<String,Object> redisTemplate
        (RedisConnectionFactory redisConnectionFactory ){
            log.info("开始创建Redis模板对象");

            RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();

            //设置redis连接工厂
            redisTemplate.setConnectionFactory(redisConnectionFactory);

            //设置key的序列化方式
            redisTemplate.setKeySerializer(new StringRedisSerializer());

            return redisTemplate;
        }
}
