package io.github.vhpontes.autovip.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VipRepositoryTest {

    private static final long DAY = VipRecord.DAY_MILLIS;
    private static final long NOW = 1_800_000_000_000L;
    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private Database database;
    private VipRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        database = Database.of("jdbc:sqlite::memory:");
        database.createTables();
        repository = new VipRepository(database);
        repository.createCodes(List.of("AAAA-BBBB-CCCC", "DDDD-EEEE-FFFF"), 30, NOW, "console");
    }

    @AfterEach
    void tearDown() {
        database.close();
    }

    @Test
    void redeemingCreatesVip() throws Exception {
        RedeemOutcome outcome = repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        assertEquals(RedeemOutcome.Status.REDEEMED, outcome.status());
        assertEquals(NOW + 30 * DAY, outcome.expiresAt());
        VipRecord vip = repository.findVip(ALICE).orElseThrow();
        assertTrue(vip.active());
        assertEquals(30, vip.daysLeft(NOW));
        VipCode code = repository.findCode("AAAA-BBBB-CCCC").orElseThrow();
        assertEquals(ALICE.toString(), code.redeemedBy());
        assertEquals("Alice", code.redeemedName());
    }

    @Test
    void codeCannotBeRedeemedTwice() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        RedeemOutcome second = repository.redeem("AAAA-BBBB-CCCC", BOB, "Bob", NOW);

        assertEquals(RedeemOutcome.Status.USED, second.status());
        assertEquals("Alice", second.usedBy());
        assertTrue(repository.findVip(BOB).isEmpty());
    }

    @Test
    void unknownCodeIsInvalid() throws Exception {
        RedeemOutcome outcome = repository.redeem("ZZZZ-ZZZZ-ZZZZ", ALICE, "Alice", NOW);

        assertEquals(RedeemOutcome.Status.INVALID, outcome.status());
        assertTrue(repository.findVip(ALICE).isEmpty());
    }

    @Test
    void secondCodeExtendsActiveVip() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        RedeemOutcome outcome = repository.redeem("DDDD-EEEE-FFFF", ALICE, "Alice", NOW + 10 * DAY);

        assertEquals(RedeemOutcome.Status.EXTENDED, outcome.status());
        assertEquals(NOW + 60 * DAY, outcome.expiresAt());
    }

    @Test
    void codeAfterExpiryStartsFromNow() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);
        long later = NOW + 40 * DAY;
        repository.end(ALICE, NOW + 30 * DAY);

        RedeemOutcome outcome = repository.redeem("DDDD-EEEE-FFFF", ALICE, "Alice", later);

        assertEquals(RedeemOutcome.Status.REDEEMED, outcome.status());
        assertEquals(later + 30 * DAY, outcome.expiresAt());
    }

    @Test
    void expiredListsOnlyActiveVipsPastTheirDate() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        assertTrue(repository.expired(NOW + 29 * DAY).isEmpty());
        List<VipRecord> expired = repository.expired(NOW + 30 * DAY);
        assertEquals(1, expired.size());
        assertEquals(ALICE, expired.get(0).uuid());
    }

    @Test
    void endIsAppliedOnce() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        assertTrue(repository.end(ALICE, NOW + DAY));
        assertFalse(repository.end(ALICE, NOW + DAY));
        assertFalse(repository.findVip(ALICE).orElseThrow().active());
        assertTrue(repository.expired(NOW + 100 * DAY).isEmpty());
    }

    @Test
    void findsVipByNameIgnoringCase() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        assertEquals(ALICE, repository.findVipByName("aLiCe").orElseThrow().uuid());
        assertTrue(repository.findVipByName("Bob").isEmpty());
    }

    @Test
    void unusedCodesExcludeRedeemedOnes() throws Exception {
        repository.redeem("AAAA-BBBB-CCCC", ALICE, "Alice", NOW);

        assertEquals(1, repository.countUnused());
        List<VipCode> unused = repository.unusedCodes(20);
        assertEquals(1, unused.size());
        assertEquals("DDDD-EEEE-FFFF", unused.get(0).code());
        assertNull(unused.get(0).redeemedAt());
    }

    @Test
    void playerInputCannotChangeTheQuery() throws Exception {
        RedeemOutcome outcome = repository.redeem("' OR '1'='1", ALICE, "Alice", NOW);

        assertEquals(RedeemOutcome.Status.INVALID, outcome.status());
        assertEquals(2, repository.countUnused());
    }
}
