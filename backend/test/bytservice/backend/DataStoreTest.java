package bytservice.backend;

import bytservice.frontend.QrForm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import org.junit.Test;

public class DataStoreTest {

    @Test
    public void importLoadsAllRecords() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertEquals(11, store.getUsers().size());
        assertEquals(7, store.getRequests().size());
        assertEquals(5, store.getComments().size());
    }

    @Test
    public void authenticationAcceptsCorrectPassword() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertTrue(store.authenticate("kasoo", "root").isPresent());
    }

    @Test
    public void authenticationRejectsWrongPassword() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertFalse(store.authenticate("kasoo", "wrong").isPresent());
        assertFalse(store.authenticate("nobody", "root").isPresent());
    }

    @Test
    public void nullMasterIsImportedAsNoMaster() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertEquals(RepairRequest.NO_MASTER, store.findRequest(4).orElseThrow().getMasterId());
    }

    @Test
    public void deletingRequestRemovesItsComments() throws IOException {
        DataStore store = DataStore.loadFromResources();
        RepairRequest request = store.findRequest(1).orElseThrow();
        store.deleteRequest(request);
        assertFalse(store.findRequest(1).isPresent());
        assertTrue(store.getCommentsOfRequest(1).isEmpty());
    }

    @Test
    public void newRequestGetsNextNumber() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertEquals(8, store.nextRequestId());
    }

    @Test
    public void loginIsUniqueIgnoringCase() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertTrue(store.isLoginTaken("KASOO"));
        assertFalse(store.isLoginTaken("freeLogin"));
    }

    @Test
    public void qualityManagerCanAttractMasterAndExtraMasterHandlesRequest() throws IOException {
        DataStore store = DataStore.loadFromResources();
        RepairRequest request = store.findRequest(2).orElseThrow();
        assertFalse(request.isHandledBy(10));
        request.getExtraMasterIds().add(10);
        assertTrue(request.isHandledBy(10));
    }

    @Test
    public void overdueRequestIsDetected() throws IOException {
        DataStore store = DataStore.loadFromResources();
        RepairRequest request = store.findRequest(1).orElseThrow();
        assertTrue(request.isOverdue(java.time.LocalDate.parse("2023-07-01")));
        assertFalse(request.isOverdue(java.time.LocalDate.parse("2023-06-10")));
    }
}
