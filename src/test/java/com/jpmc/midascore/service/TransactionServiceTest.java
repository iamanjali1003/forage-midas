package com.jpmc.midascore.service;

import com.jpmc.midascore.entity.TransactionRecord;
import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.foundation.Transaction;
import com.jpmc.midascore.repository.TransactionRepository;
import com.jpmc.midascore.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransactionServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private IncentiveService incentiveService;

    private TransactionService service;
    private UserRecord alice;
    private UserRecord bob;

    @BeforeEach
    void setUp() {
        service = new TransactionService(userRepository, transactionRepository, incentiveService);
        alice = new UserRecord("alice", 100f);
        bob = new UserRecord("bob", 50f);
        when(userRepository.findById(1L)).thenReturn(alice);
        when(userRepository.findById(2L)).thenReturn(bob);
    }

    @Test
    void movesTheAmountAndAddsTheIncentive() {
        when(incentiveService.getIncentive(any())).thenReturn(5f);

        boolean processed = service.processTransaction(new Transaction(1, 2, 30f));

        assertThat(processed).isTrue();
        assertThat(alice.getBalance()).isEqualTo(70f);
        assertThat(bob.getBalance()).isEqualTo(85f);
        verify(transactionRepository).save(any(TransactionRecord.class));
    }

    @ParameterizedTest
    @ValueSource(floats = {0f, -0f, -10f})
    void rejectsAnAmountThatIsNotPositive(float amount) {
        boolean processed = service.processTransaction(new Transaction(1, 2, amount));

        assertThat(processed).isFalse();
        assertUnchanged();
    }

    @Test
    void rejectsASenderPayingThemselves() {
        boolean processed = service.processTransaction(new Transaction(1, 1, 30f));

        assertThat(processed).isFalse();
        assertUnchanged();
    }

    @Test
    void rejectsAnUnknownSender() {
        assertThat(service.processTransaction(new Transaction(9, 2, 30f))).isFalse();
        assertUnchanged();
    }

    @Test
    void rejectsAnUnknownRecipient() {
        assertThat(service.processTransaction(new Transaction(1, 9, 30f))).isFalse();
        assertUnchanged();
    }

    @Test
    void rejectsAnAmountTheSenderCannotCover() {
        assertThat(service.processTransaction(new Transaction(1, 2, 100.01f))).isFalse();
        assertUnchanged();
    }

    @Test
    void allowsSpendingTheWholeBalance() {
        assertThat(service.processTransaction(new Transaction(1, 2, 100f))).isTrue();
        assertThat(alice.getBalance()).isZero();
    }

    private void assertUnchanged() {
        assertThat(alice.getBalance()).isEqualTo(100f);
        assertThat(bob.getBalance()).isEqualTo(50f);
        verifyNoInteractions(incentiveService);
        verify(userRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }
}
