package com.itamas;
import java.util.HashMap;
import java.util.Map;
/** Both header spellings feed the same HMAC/replay validation, never bypass it. */
final class VoWLANHeaderCompatibility {
    static Map<String,String> normalize(Map<String,String> headers) {
        Map<String,String> result = new HashMap<>(headers);
        for (String suffix : new String[]{"version", "timestamp", "nonce", "signature"}) {
            String stable = "x-airsim-vowlan-" + suffix, renamed = "x-itamas-vowlan-" + suffix;
            if (!result.containsKey(stable) && result.containsKey(renamed)) result.put(stable, result.get(renamed));
        }
        return result;
    }
}
