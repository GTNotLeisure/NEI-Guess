package com.hfstudio.neiguess.client.input;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class PointerCapture<T> {

    private final Map<Integer, T> owners = new HashMap<>();

    public void press(T owner, int button) {
        if (button < 0) return;
        owners.put(button, Objects.requireNonNull(owner, "owner"));
    }

    public boolean release(int button) {
        return owners.remove(button) != null;
    }

    public boolean ownedBy(T owner) {
        for (T captured : owners.values()) {
            if (captured == owner) return true;
        }
        return false;
    }

    public void clear() {
        owners.clear();
    }
}
