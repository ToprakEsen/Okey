package io.github.toprakesen.okey.game;

import org.junit.Test;

public class SimYuzbirBTest {
    @Test public void simulate() { EngineTest.simulate(Game.Mode.YUZBIR, 150, 150, false, false); }
}
