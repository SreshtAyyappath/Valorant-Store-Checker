package com.sresht.valorantstore;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class RiotStoreService {

    private final RestTemplate restTemplate;
    private volatile String accessToken;

    public RiotStoreService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void setAccessToken(String token) {
        this.accessToken = token;
    }

    public String getAccessToken() {
        if (accessToken == null) {
            throw new IllegalStateException("Access token not set");
        }
        return accessToken;
    }

    /* =======================
       RIOT INTERNAL CALLS
       ======================= */

    private String fetchEntitlementsToken() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(getAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON); // 🔥 THIS FIXES 415
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<String> entity = new HttpEntity<>("{}", headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                "https://entitlements.auth.riotgames.com/api/token/v1",
                HttpMethod.POST,
                entity,
                Map.class
        );

        return (String) response.getBody().get("entitlements_token");
    }


    private String fetchPuuid() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(getAccessToken());

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                "https://auth.riotgames.com/userinfo",
                HttpMethod.GET,
                entity,
                Map.class
        );

        return (String) response.getBody().get("sub");
    }

    private String fetchShard() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(getAccessToken());

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                "https://riot-geo.pas.si.riotgames.com/pas/v1/product/valorant",
                HttpMethod.GET,
                entity,
                Map.class
        );

        Map affinities = (Map) response.getBody().get("affinities");
        return (String) affinities.get("live"); // "ap", "eu", "na", "kr"
    }


    public Map fetchStorefront() {
        String entitlementsToken = fetchEntitlementsToken();
        String puuid = fetchPuuid();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(getAccessToken());
        headers.add("X-Riot-Entitlements-JWT", entitlementsToken);

        headers.add(
                "X-Riot-ClientPlatform",
                "ew0KCSJwbGF0Zm9ybVR5cGUiOiAiUEMiLA0KCSJwbGF0Zm9ybU9TIjogIldpbmRvd3MiLA0KCSJwbGF0Zm9ybU9TVmVyc2lvbiI6ICIxMC4wLjE5MDQ1LjEiLA0KCSJwbGF0Zm9ybUNoaXBzZXQiOiAiVW5rbm93biINCn0="
        );

        headers.add("X-Riot-ClientVersion", "release-08.11-shipping-20-919707");
        headers.add("X-Riot-ClientRegion", "AP");

        headers.add(
                "User-Agent",
                "RiotClient/63.0.3.4972229.4789131 rso-auth"
        );

        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                "https://pd.ap.a.pvp.net/store/v3/storefront/" + puuid,
                HttpMethod.POST,                // 🔥 POST, NOT GET
                new HttpEntity<>("{}", headers), // 🔥 EMPTY JSON BODY
                Map.class
        );


        return response.getBody();
    }




    /* =======================
       STATIC SKIN DATA
       ======================= */

    private Map<String, Map> fetchAllSkins() {
        ResponseEntity<Map> response = restTemplate.getForEntity(
                "https://valorant-api.com/v1/weapons/skins",
                Map.class
        );

        List<Map> data = (List<Map>) response.getBody().get("data");

        return data.stream()
                .collect(Collectors.toMap(
                        skin -> (String) skin.get("uuid"),
                        skin -> skin
                ));
    }

    private List<String> extractDailySkinUuids(Map storefront) {
        Map skinsPanel = (Map) storefront.get("SkinsPanelLayout");
        return (List<String>) skinsPanel.get("SingleItemOffers");
    }


    private Map<String, Integer> extractPrices(Map storefront) {
        Map skinsPanel = (Map) storefront.get("SkinsPanelLayout");
        List<Map> offers = (List<Map>) skinsPanel.get("SingleItemStoreOffers");

        return offers.stream()
                .collect(Collectors.toMap(
                        offer -> (String) offer.get("OfferID"),
                        offer -> {
                            Map<String, Integer> cost =
                                    (Map<String, Integer>) offer.get("Cost");
                            return cost.values().iterator().next(); // VP price
                        }
                ));
    }


    /* =======================
       CLEAN API RESPONSE
       ======================= */

    public StoreResponse getCleanStore() {
        Map storefront = fetchStorefront();

        List<String> dailyUuids = extractDailySkinUuids(storefront);
        Map<String, Map> allSkins = fetchAllSkins();
        Map<String, Integer> prices = extractPrices(storefront);


        long expiresIn = ((Number)
                ((Map) storefront.get("SkinsPanelLayout"))
                        .get("SingleItemOffersRemainingDurationInSeconds")
        ).longValue();

        List<SkinDto> skins = dailyUuids.stream()
                .map(uuid -> {
                    Map skin = allSkins.get(uuid);
                    if (skin == null) return null;

                    String name = (String) skin.get("displayName");
                    String icon = (String) skin.get("displayIcon");

                    Map weapon = (Map) skin.get("weapon");
                    String weaponName = weapon != null
                            ? (String) weapon.get("displayName")
                            : "Unknown";

                    Map rarity = (Map) skin.get("rarity");
                    String rarityName = rarity != null
                            ? (String) rarity.get("displayName")
                            : "Standard";

                    Integer price = prices.get(uuid);

                    return new SkinDto(
                            name,
                            weaponName,
                            icon,
                            rarityName,
                            price
                    );
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList()); // Java 8 safe

        return new StoreResponse(expiresIn, skins);
    }
}
