import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { once } from "node:events";
import { createInterface } from "node:readline";

const server = spawn("java", ["-cp", process.argv[2] || "out", "chat.ChatWebServer", "18089"], {
  stdio: ["ignore", "pipe", "inherit"]
});
const timer = setTimeout(() => server.kill(), 15000);
const base = "http://127.0.0.1:18089";
try {
  const lines = createInterface({input:server.stdout});
  let ready = false;
  for await (const line of lines) {
    if (line.includes("Local browser")) { ready = true; break; }
  }
  assert.ok(ready);
  const page = await fetch(base);
  assert.equal(page.status, 200);
  new Function((await page.text()).split("<script>")[1].split("</script>")[0]);
  const post = async (path, user, fields, expected = 200) => {
    const response = await fetch(base + "/api/" + path, {
      method:"POST", headers:{Authorization:"Bearer " + user.key},
      body:new URLSearchParams({userId:user.userId, ...fields})
    });
    assert.equal(response.status, expected, path);
    return response.json();
  };
  const register = name => post("users", {}, {name});
  const a = await register("One"), b = await register("Two"), c = await register("Three");
  const {chatId} = await post("rooms/group", a, {groupName:"Test", memberIds:b.userId});
  const state = (user, tag) => fetch(base + "/api/state?userId=" + user.userId + "&activeRoomId=" + chatId,
    {headers:{Authorization:"Bearer " + user.key, ...(tag ? {"If-None-Match":tag} : {})}});
  assert.equal((await state({...b,key:a.key})).status,401);
  await post("rooms/add-member", c, {chatId,targetUserId:c.userId},403);
  await post("rooms/add-member", b, {chatId,targetUserId:c.userId});
  const first = await state(b);
  const tag = first.headers.get("etag");
  assert.equal((await state(b,tag)).status,304);
  await post("messages/send", a, {chatId,text:"sample-private-text"});
  const result = await (await state(b,tag)).json();
  const [message] = result.activeRoom.messages;
  assert.equal(message.content, "sample-private-text");
  await post("messages/delete",b,{chatId,msgId:message.msgId},403);
  await post("messages/delete",a,{chatId,msgId:message.msgId});
  const deleted = await (await state(b)).json();
  assert.equal(deleted.activeRoom.messages[0].isDeleted,true);
  assert.ok(!JSON.stringify(deleted).includes("sample-private-text"));
  console.log("HTTP integration checks passed");
} finally {
  clearTimeout(timer);
  if (server.exitCode === null && !server.signalCode) {
    const exited = once(server,"exit");
    server.kill();
    await exited;
  }
}
