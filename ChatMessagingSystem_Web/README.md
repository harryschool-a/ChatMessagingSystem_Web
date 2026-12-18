# Chat / Messaging System — Web Edition (OOP Group 8)

## 最快啟動方式（Windows 一鍵啟動）

1. 解壓縮 `ChatMessagingSystem_Web.zip`。
2. 進到資料夾後，直接**點兩下 `run-web.bat`**。
3. 瀏覽器會自動打開 `http://localhost:8080`！
4. **多人連線測試**：
   - **同台電腦**：再開一個瀏覽器分頁（或無痕視窗）打開 `http://localhost:8080`，右上角切換不同使用者（例如分頁 A 用 `Alice`，分頁 B 用 `Bob`），就能即時互傳訊息！
   - **同一個 Wi-Fi（手機／同學筆電）**：看黑色視窗印出的 `Same Wi-Fi : http://192.168.x.x:8080`，別人用手機或筆電打開這個網址就能一起聊天。

## 專案結構

- `src/chat/MessageService.java`、`Notifiable.java`、`ChatRoom.java`、`PrivateChat.java`、`GroupChat.java`、`User.java`、`Message.java`：完整對應 Group 8 UML 設計。
- `src/chat/ChatSystem.java`：使用者與聊天室管理層。
- `src/chat/ChatWebServer.java`：Java 內建 `HttpServer`（不需安裝任何套件），將所有網頁操作直接導向上述 Java UML 類別。
- `src/chat/Main.java`：原本的終端機互動與 OOP 自動化驗證程式（依然保留，可用 `java -cp out chat.Main` 執行）。
- `web/index.html`：Messenger 風格網頁介面（支援即時傳訊、未讀紅點、編輯、軟刪除、搜尋、`Notifiable` 通知收件匣、成員管理多型測試）。
- `run-web.bat` / `run-web.sh`：一鍵編譯並啟動網頁伺服器。
