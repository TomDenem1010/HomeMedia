package com.home.media.difference.service.phone;

import com.home.media.difference.windows.WindowsAutomation.Dispatch;

record PhoneFolder(Dispatch handle, String name, String path) {

    String childPath(String name) {
        return path + "\\" + name;
    }
}
