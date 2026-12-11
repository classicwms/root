package com.tekclover.wms.api.enterprise.config.kafka;

import com.tekclover.wms.api.enterprise.model.kafka.*;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConsumerConfig {


    private <T> ConsumerFactory<String, T> createConsumerFactory(Class<T> clazz, String groupId) {
        JsonDeserializer<T> deserializer = new JsonDeserializer<>(clazz, false);
        deserializer.addTrustedPackages("*");
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.FETCH_MAX_BYTES_CONFIG, 52428800); // 50 MB
        props.put(ConsumerConfig.MAX_PARTITION_FETCH_BYTES_CONFIG, 52428800); // 50 MB
        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                deserializer
        );
    }

    @Bean
    public ConsumerFactory<String, OutboundOrderEvent> outboundOrderProcessConsumerFactory() {
        return createConsumerFactory(OutboundOrderEvent.class, "outboundorder-processing-group-v1");
    }
    @Bean
    public ConsumerFactory<String, SalesInvoiceEvent> salesInvoiceConsumerFactory() {
        return createConsumerFactory(SalesInvoiceEvent.class, "sales-invoice-group-v1");
    }
    @Bean
    public ConsumerFactory<String, PreOutboundHeaderSaveEvent> preOutboundHeaderSaveConsumerFactory() {
        return createConsumerFactory(PreOutboundHeaderSaveEvent.class, "preoutboundheader-save-group-v1");
    }
    @Bean
    public ConsumerFactory<String, OrderManagementHeaderEvent> orderManagementHeaderSaveConsumerFactory() {
        return createConsumerFactory(OrderManagementHeaderEvent.class, "ordermanagementheader-save-group-v1");
    }
    @Bean
    public ConsumerFactory<String, OutboundHeaderSaveEvent> outboundHeaderSaveConsumerFactory() {
        return createConsumerFactory(OutboundHeaderSaveEvent.class, "outboundheader-save-group-v1");
    }
    @Bean
    public ConsumerFactory<String, PreOutboundLineEvent> preOutboundLineSaveConsumerFactory() {
        return createConsumerFactory(PreOutboundLineEvent.class, "preoutboundline-save-group-v1");
    }
    @Bean
    public ConsumerFactory<String, OutboundLineSaveEvent> outboundLineSaveConsumerFactory() {
        return createConsumerFactory(OutboundLineSaveEvent.class, "outboundline-save-group-v1");
    }
    @Bean
    public ConsumerFactory<String, PickupHeaderV2Event> pickupHeaderSaveConsumerFactory() {
        return createConsumerFactory(PickupHeaderV2Event.class, "pickupheader-save-group-v1");
    }
    @Bean
    public ConsumerFactory<String, PickListCancellationEvent> pickListCancellationConsumerFactory() {
        return createConsumerFactory(PickListCancellationEvent.class, "picklist-cancellation-group-v1");
    }

    @Bean("outboundOrderProcessingListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, OutboundOrderEvent> pickupLineListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OutboundOrderEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(outboundOrderProcessConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("salesInvoiceListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, SalesInvoiceEvent> salesInvoiceListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, SalesInvoiceEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(salesInvoiceConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("preOutboundHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PreOutboundHeaderSaveEvent> preOutboundHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PreOutboundHeaderSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(preOutboundHeaderSaveConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("orderManagementHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, OrderManagementHeaderEvent> orderManagementHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OrderManagementHeaderEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(orderManagementHeaderSaveConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("outboundHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, OutboundHeaderSaveEvent> outboundHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OutboundHeaderSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(outboundHeaderSaveConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("preOutboundLineSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PreOutboundLineEvent> preOutboundLineSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PreOutboundLineEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(preOutboundLineSaveConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("outboundLineSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, OutboundLineSaveEvent> outboundLineSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OutboundLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(outboundLineSaveConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("pickupHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PickupHeaderV2Event> pickupHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PickupHeaderV2Event> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(pickupHeaderSaveConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
    @Bean("pickListCancellationListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PickListCancellationEvent> pickListCancellationListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PickListCancellationEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(pickListCancellationConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }
}