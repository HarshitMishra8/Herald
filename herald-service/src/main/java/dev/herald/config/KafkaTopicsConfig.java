package dev.herald.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
class KafkaTopicsConfig {

    @Bean
    NewTopic eventsTopic(HeraldProperties props) {
        return TopicBuilder.name(props.topics().events())
                .partitions(props.topics().partitions())
                .replicas(1)
                .build();
    }

    @Bean
    NewTopic deliveriesTopic(HeraldProperties props) {
        return TopicBuilder.name(props.topics().deliveries())
                .partitions(props.topics().partitions())
                .replicas(1)
                .build();
    }
}
