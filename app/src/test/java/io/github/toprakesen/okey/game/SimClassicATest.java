package io.github.toprakesen.okey.game;

import org.junit.Test;

public class SimClassicATest {
    @Test public void simulate() { EngineTest.simulate(Game.Mode.CLASSIC, 0, 100, false, false); }
}
