package net.nikenmar.compactf3plus;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The Flowgen line's label per backend, and the bridge with no Flowgen on the classpath. */
class FlowgenBridgeTest {

    @Test
    void eachBackendHasItsOwnLabel() {
        assertEquals("MCFG", FlowgenBridge.label("mcflow"));
        assertEquals("LSFG", FlowgenBridge.label("lsfg"));
    }

    @Test
    void anythingElseIsPlainFrameGeneration() {
        assertEquals("FG", FlowgenBridge.label(null));
        assertEquals("FG", FlowgenBridge.label(""));
        assertEquals("FG", FlowgenBridge.label("some_later_backend"));
    }

    @Test
    void withoutFlowgenThereIsNoReading() {
        assertFalse(FlowgenBridge.isInstalled());
        assertNull(FlowgenBridge.read());
    }
}
