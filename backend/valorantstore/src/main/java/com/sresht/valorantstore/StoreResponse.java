package com.sresht.valorantstore;

import java.util.List;

public class StoreResponse {
    private long expiresIn;
    private List<SkinDto> skins;

    public StoreResponse(long expiresIn, List<SkinDto> skins) {
        this.expiresIn = expiresIn;
        this.skins = skins;
    }


    public long getExpiresIn() { return expiresIn; }
    public List<SkinDto> getSkins() { return skins; }
}
