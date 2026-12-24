package io.github.toprakesen.okey.game;

import org.junit.Test;

public class SimClassicCTest {
    @Test public void simulate() { EngineTest.simulate(Game.Mode.CLASSIC, 200, 100, false, false); }
}
