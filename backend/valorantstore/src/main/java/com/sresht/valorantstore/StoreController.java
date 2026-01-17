package com.sresht.valorantstore;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class StoreController {

    private final RiotStoreService riotStoreService;

    public StoreController(RiotStoreService riotStoreService) {
        this.riotStoreService = riotStoreService;
    }

    @PostMapping("/auth/token")
    public void setToken(@RequestBody TokenRequest request) {
        riotStoreService.setAccessToken(request.getAccessToken());
    }


    @GetMapping("/store")
    public Object getStore() {
        return riotStoreService.fetchStorefront();
    }

    static class TokenRequest {
        private String accessToken;
        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    }
}
