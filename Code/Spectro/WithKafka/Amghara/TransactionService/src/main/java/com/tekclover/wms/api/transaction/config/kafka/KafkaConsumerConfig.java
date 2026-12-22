package com.tekclover.wms.api.transaction.config.kafka;

import com.tekclover.wms.api.transaction.model.dto.ImBasicData1;
import com.tekclover.wms.api.transaction.model.kafka.*;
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
    public ConsumerFactory<String, PickupLineEvent> pickupLineConsumerFactory() {
        return createConsumerFactory(PickupLineEvent.class, "pickupline-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, PickupLineCreateEvent> pickupLineCreateConsumerFactory() {
        return createConsumerFactory(PickupLineCreateEvent.class, "pickupline-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, UpdatePickupHeaderEvent> updatePickupHeaderEventConsumerFactory() {
        return createConsumerFactory(UpdatePickupHeaderEvent.class, "pickupheader-update-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, QualityLineSaveEvent> qualityLineCreateEventConsumerFactory() {
        return createConsumerFactory(QualityLineSaveEvent.class, "qualityline-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, QualityLineCreateEvent> qualityLineProcessConsumerFactory() {
        return createConsumerFactory(QualityLineCreateEvent.class, "qualityline-create-topic-v7");
    }

    @Bean
    public ConsumerFactory<String, QualityHeaderUpdateEvent> qualityHeaderUpdateEventConsumerFactory() {
        return createConsumerFactory(QualityHeaderUpdateEvent.class, "qualityheader-update-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, OutboundLineInterimSaveEvent> outboundLineInterimSaveEventConsumerFactory() {
        return createConsumerFactory(OutboundLineInterimSaveEvent.class, "outboundlineinterim-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, QualityLineSaveEvent> dlvQtyUpdateEventConsumerFactory() {
        return createConsumerFactory(QualityLineSaveEvent.class, "dlv_qty-update-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, DeliveryConfirmEvent> deliveryConfirmEventConsumerFactory() {
        return createConsumerFactory(DeliveryConfirmEvent.class, "delivery-confirm-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, ImBasicData1Event> imBasicData1ConsumerFactory() {
        return createConsumerFactory(ImBasicData1Event.class, "imbasicdata1-create-topic-v1");
    }

    public ConsumerFactory<String, InboundOrderEvent> inboundOrderConsumerFactory() {
        return createConsumerFactory(InboundOrderEvent.class, "inboundorder-create-topic-v1");
    }

    @Bean("pickupLineListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PickupLineEvent> pickupLineListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PickupLineEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(pickupLineConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("pickupLineSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PickupLineCreateEvent> pickupLineCreateListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PickupLineCreateEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(pickupLineCreateConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("updatePickupHeaderListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, UpdatePickupHeaderEvent> updatePickupHeaderEventListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, UpdatePickupHeaderEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(updatePickupHeaderEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("qualitylineListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, QualityLineSaveEvent> qualityLineListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, QualityLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(qualityLineCreateEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("qualityLineProcessListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, QualityLineCreateEvent> qualityLineProcessListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, QualityLineCreateEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(qualityLineProcessConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("qualityHeaderUpdateListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, QualityHeaderUpdateEvent> qualityHeaderListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, QualityHeaderUpdateEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(qualityHeaderUpdateEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("outboundlineInterimListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, OutboundLineInterimSaveEvent> outboundLineInterimListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, OutboundLineInterimSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(outboundLineInterimSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("dlvQtyInterimListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, QualityLineSaveEvent> dlvQtyUpdateInterimListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, QualityLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(dlvQtyUpdateEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("deliveryConfirmInterimListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, DeliveryConfirmEvent> deliveryConfirmEventConcurrentKafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, DeliveryConfirmEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(deliveryConfirmEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("inboundOrderCreateListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, InboundOrderEvent> inboundOrderListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, InboundOrderEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(inboundOrderConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, InboundHeaderSaveEvent> inboundHeaderSaveEventConsumerFactory() {
        return createConsumerFactory(InboundHeaderSaveEvent.class, "inboundheader-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, PreInboundHeaderSaveEvent> preInboundHeaderSaveEventConsumerFactory() {
        return createConsumerFactory(PreInboundHeaderSaveEvent.class, "preinboundheader-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, PreInboundLineSaveEvent> preInboundLineSaveEventConsumerFactory() {
        return createConsumerFactory(PreInboundLineSaveEvent.class, "preinboundline-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, StagingHeaderSaveEvent> stagingHeaderSaveEventConsumerFactory() {
        return createConsumerFactory(StagingHeaderSaveEvent.class, "stagingheader-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, StagingLineSaveEvent> stagingLineSaveEventConsumerFactory() {
        return createConsumerFactory(StagingLineSaveEvent.class, "stagingline-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, InboundLineSaveEvent> inboundLineSaveEventConsumerFactory() {
        return createConsumerFactory(InboundLineSaveEvent.class, "inboundline-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, GrHeaderSaveEvent> grHeaderSaveEventConsumerFactory() {
        return createConsumerFactory(GrHeaderSaveEvent.class, "grheader-save-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, InboundLineSaveEvent> directStockEventConsumerFactory() {
        return createConsumerFactory(InboundLineSaveEvent.class, "directstockrecepit-save-topic-v1");
    }

     @Bean
    public ConsumerFactory<String, CycleCountOrderEvent> cycleCountOrderEventConsumerFactory() {
        return createConsumerFactory(CycleCountOrderEvent.class, "cyclecountorder-processing-topic-v1");
    }

    @Bean
    public ConsumerFactory<String, StockAdjustmentEvent> stockAdjustmentOrderEventConsumerFactory() {
        return createConsumerFactory(StockAdjustmentEvent.class, "stockadjustment-save-topic-v1");
    }

    @Bean("inboundHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, InboundHeaderSaveEvent> inboundHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, InboundHeaderSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(inboundHeaderSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("preInboundHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PreInboundHeaderSaveEvent> preInboundHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PreInboundHeaderSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(preInboundHeaderSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("preInboundLineSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, PreInboundLineSaveEvent> preInboundLineSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, PreInboundLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(preInboundLineSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("stagingHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, StagingHeaderSaveEvent> stagingHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, StagingHeaderSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(stagingHeaderSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("stagingLineSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, StagingLineSaveEvent> stagingLineSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, StagingLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(stagingLineSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("inboundLineSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, InboundLineSaveEvent> inboundLineSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, InboundLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(inboundLineSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("grHeaderSaveListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, GrHeaderSaveEvent> grHeaderSaveListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, GrHeaderSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(grHeaderSaveEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("directStockRecepitListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, InboundLineSaveEvent> directStockListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, InboundLineSaveEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(directStockEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

 @Bean("cycleCountOrderListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, CycleCountOrderEvent> cycleCountListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, CycleCountOrderEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(cycleCountOrderEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("stockAdjustmentListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, StockAdjustmentEvent> stockAdjustListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, StockAdjustmentEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(stockAdjustmentOrderEventConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

    @Bean("imBasicDataListenerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, ImBasicData1Event> imBasicData1EventListenerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, ImBasicData1Event> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(imBasicData1ConsumerFactory());
        factory.setConcurrency(10);
        return factory;
    }

}