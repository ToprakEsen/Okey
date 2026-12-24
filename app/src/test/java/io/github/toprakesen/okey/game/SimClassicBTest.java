package io.github.toprakesen.okey.game;

import org.junit.Test;

public class SimClassicBTest {
    @Test public void simulate() { EngineTest.simulate(Game.Mode.CLASSIC, 100, 100, false, false); }
}
