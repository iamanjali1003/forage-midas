package com.jpmc.midascore.config;

import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.foundation.Transaction;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.serialization.Deserializer;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The consumer's JsonDeserializer is set up with setUseTypeMapperForKey(true),
 * so it reads the class to build from the __Key_TypeId__ header. Only classes in
 * the foundation package, where Transaction lives, may be named there.
 */
class KafkaConfigTest {

    private static final byte[] BODY =
            "{\"senderId\":1,\"recipientId\":2,\"amount\":30.0}".getBytes(StandardCharsets.UTF_8);

    private final Deserializer<Transaction> deserializer = valueDeserializer();

    private static Deserializer<Transaction> valueDeserializer() {
        KafkaConfig config = new KafkaConfig();
        ReflectionTestUtils.setField(config, "bootstrapServers", "localhost:9092");
        return config.consumerFactory().getValueDeserializer();
    }

    private static RecordHeaders typeHeader(String className) {
        RecordHeaders headers = new RecordHeaders();
        headers.add("__Key_TypeId__", className.getBytes(StandardCharsets.UTF_8));
        return headers;
    }

    @Test
    void readsATransactionTypedFromTheFoundationPackage() {
        Transaction transaction = deserializer.deserialize("trader-updates",
                typeHeader(Transaction.class.getName()), BODY);

        assertThat(transaction.getSenderId()).isEqualTo(1);
        assertThat(transaction.getRecipientId()).isEqualTo(2);
        assertThat(transaction.getAmount()).isEqualTo(30f);
    }

    @Test
    void refusesAClassFromAnyOtherPackage() {
        assertThatThrownBy(() -> deserializer.deserialize("trader-updates",
                typeHeader(UserRecord.class.getName()), BODY))
                .hasMessageContaining("not in the trusted packages");
    }
}
