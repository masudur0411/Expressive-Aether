package io.github.nemynew.expressiveweather.ui.rear;

interface IShizukuRearService {
    void destroy();
    int getUid();
    String exec(String command);
}
