import assert from "node:assert/strict";
import { test } from "node:test";
import { buildChatRequestBody, parseChatInput } from "./chat";
import { buildRequestBody, parseNudgeInput } from "./nudge";
import { chatInstruction, isKnownPersona, nudgeInstruction, personaIds } from "./prompts";

const systemText = (body: object): string =>
  (body as { systemInstruction: { parts: { text: string }[] } }).systemInstruction.parts[0].text;

test("knows the eight personas the app offers and nothing inherited", () => {
  assert.deepEqual(personaIds().sort(), ["babe", "boyfriend", "cat", "chill", "coworker", "crush", "genz", "sprout"]);
  assert.equal(isKnownPersona("toString"), false);
  assert.equal(isKnownPersona(42), false);
});

test("puts the guardrails first, then the persona, then the task", () => {
  for (const id of personaIds()) {
    const nudge = nudgeInstruction(id);
    assert.ok(nudge.startsWith("Bạn là nhân vật đồng hành"), id);
    assert.ok(nudge.includes("Xưng hô:"), `${id} must state its pronouns`);
    assert.ok(nudge.endsWith("Luôn trả về JSON theo đúng schema quy định."), id);
    assert.ok(chatInstruction(id).includes("drankMl"), id);
  }
  assert.throws(() => nudgeInstruction("boss"));
});

test("sends the persona prompt as the system instruction for both callables", () => {
  const nudge = parseNudgeInput({ personaId: "boyfriend", timeContext: "09:05 sáng thứ 2", currentMl: 0, targetMl: 2000 });
  assert.equal(systemText(buildRequestBody(nudge)), nudgeInstruction("boyfriend"));
  const chat = parseChatInput({ ...nudge, personaId: "chill", cupMl: 250, history: [], message: "chào" });
  assert.equal(systemText(buildChatRequestBody(chat)), chatInstruction("chill"));
});
