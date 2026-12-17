package com.frontline.tickets;

import static org.assertj.core.api.Assertions.assertThat;

import com.frontline.tickets.dto.ClaimRequest;
import com.frontline.tickets.dto.ClaimResult;
import com.frontline.tickets.dto.TicketTypeRequest;
import com.frontline.tickets.exception.SoldOutException;
import com.frontline.tickets.service.ClaimService;
import com.frontline.tickets.service.TicketTypeService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ClaimServiceConcurrencyTest {

    private static final Long EVENT_ID = 2L;
    private static final int PLACES = 5;
    private static final int REQUESTS = 20;
    // One round can pass by luck, so each round races for a new ticket type
    private static final int ROUNDS = 100;

    @Autowired
    private ClaimService claimService;

    @Autowired
    private TicketTypeService ticketTypeService;

    @Test
    void theSameClaimSentManyTimesAtOnceIssuesOneTicket() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            String key = "round-" + round + "-key";
            Long typeId = createTicketType(round);

            List<ClaimResult> results = claimAllAtOnce(typeId, requestNumber -> key);

            assertThat(results).hasSize(REQUESTS);
            assertThat(results).filteredOn(ClaimResult::created).hasSize(1);
            assertThat(results)
                    .extracting(result -> result.claim().id())
                    .containsOnly((long) round);
            assertThat(claimService.listForEvent(EVENT_ID)).hasSize(round);
        }
    }

    @Test
    void differentClaimsSentAtOnceNeverOversell() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            String prefix = "round-" + round + "-key-";
            Long typeId = createTicketType(round);

            List<ClaimResult> results =
                    claimAllAtOnce(typeId, requestNumber -> prefix + requestNumber);

            assertThat(results).hasSize(PLACES).allMatch(ClaimResult::created);
            assertThat(claimService.listForEvent(EVENT_ID)).hasSize(PLACES * round);
        }
    }

    private Long createTicketType(int round) {
        return ticketTypeService.create(EVENT_ID,
                new TicketTypeRequest("Round " + round, new BigDecimal("300.00"), PLACES)).id();
    }

    // Returns the claims that got a ticket and leaves out the ones refused as sold out
    private List<ClaimResult> claimAllAtOnce(Long typeId, IntFunction<String> keyFor)
            throws Exception {
        CountDownLatch ready = new CountDownLatch(REQUESTS);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(REQUESTS)) {
            List<Future<Optional<ClaimResult>>> pending = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                String key = keyFor.apply(i);
                pending.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return claimUnlessSoldOut(typeId, key);
                }));
            }
            ready.await();
            start.countDown();
            return issuedClaims(pending);
        }
    }

    private Optional<ClaimResult> claimUnlessSoldOut(Long typeId, String key) {
        ClaimRequest request = new ClaimRequest(typeId, "Ama Mensah", "ama@example.com");
        try {
            return Optional.of(claimService.claim(EVENT_ID, key, request));
        } catch (SoldOutException e) {
            return Optional.empty();
        }
    }

    private List<ClaimResult> issuedClaims(List<Future<Optional<ClaimResult>>> pending)
            throws Exception {
        List<ClaimResult> issued = new ArrayList<>();
        for (Future<Optional<ClaimResult>> future : pending) {
            future.get().ifPresent(issued::add);
        }
        return issued;
    }
}
