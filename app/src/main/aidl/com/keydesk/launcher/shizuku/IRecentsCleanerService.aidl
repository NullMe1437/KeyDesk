package com.keydesk.launcher.shizuku;

interface IRecentsCleanerService {
    void destroy() = 16777114;
    String clearRecents(in String[] protectedPackages) = 1;
}
