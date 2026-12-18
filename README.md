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
- `index.html`：Messenger 風格網頁介面（支援即時傳訊、未讀紅點、編輯、軟刪除、搜尋、`Notifiable` 通知收件匣、成員管理多型測試）。
- `run-web.bat` / `run-web.sh`：一鍵編譯並啟動網頁伺服器。

## 登入與測試

- 使用 JDK 11 以上版本。啟動後，從右上角選擇 Alice、Bob 或 Charlie，輸入伺服器視窗中該帳號的 access key。不同分頁可分別登入。
- 新使用者註冊時請複製並保存金鑰。切換帳號或登出會移除目前分頁的舊金鑰。
- 群組成員可邀請新成員，只有管理員能移除成員。通知只顯示寄件者、時間與訊息編號。
- 此版本使用記憶體儲存。重啟後聊天與新帳號會消失，預設帳號的金鑰也會更新。HTTP 未加密，僅供本機或可信任的教學網路使用。
- 編譯至 out 後，可用 Node.js 18 以上執行 `node test-web.mjs`，測試會在 18089 埠啟動獨立伺服器並於結束時關閉。

GitHub Pages 可從根目錄發布靜態介面。聊天功能需要另行部署 Java 伺服器，並將 /api/ 請求導向該伺服器。
