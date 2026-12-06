/** Persona prompts and shared rules, from the app's assets/prompts.json so both sides send the same instructions. */

import { readFileSync } from "node:fs";
import { join } from "node:path";

interface PromptFile {
  guardrails: string[];
  nudgeTask: string[];
  chatTask: string[];
  personas: Record<string, string[]>;
}

// scripts/copy-prompts.js puts the file next to the compiled code at build time.
const PROMPTS = JSON.parse(readFileSync(join(__dirname, "prompts.json"), "utf8")) as PromptFile;

/** hasOwn, not `in`: inherited keys like "__proto__" or "toString" must not pass. */
export function isKnownPersona(personaId: unknown): personaId is string {
  return typeof personaId === "string" && Object.hasOwn(PROMPTS.personas, personaId);
}

export function personaIds(): string[] {
  return Object.keys(PROMPTS.personas);
}

function compose(personaId: string, task: string[]): string {
  if (!isKnownPersona(personaId)) throw new Error(`No prompt for persona ${personaId}`);
  return [PROMPTS.guardrails, PROMPTS.personas[personaId], task].map((lines) => lines.join("\n")).join("\n\n");
}

export function nudgeInstruction(personaId: string): string {
  return compose(personaId, PROMPTS.nudgeTask);
}

export function chatInstruction(personaId: string): string {
  return compose(personaId, PROMPTS.chatTask);
}
