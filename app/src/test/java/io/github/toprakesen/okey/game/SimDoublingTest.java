package io.github.toprakesen.okey.game;

import org.junit.Test;

public class SimDoublingTest {
    @Test public void simulate() { EngineTest.simulate(Game.Mode.YUZBIR, 0, 150, false, true); }
}
