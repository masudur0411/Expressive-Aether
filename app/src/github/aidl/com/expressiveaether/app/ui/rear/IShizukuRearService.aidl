package com.expressiveaether.app.ui.rear;

interface IShizukuRearService {
    void destroy();
    int getUid();
    String exec(String command);
}
