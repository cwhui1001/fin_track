import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach, vi } from "vitest";
import { TextDecoder, TextEncoder } from "node:util";
afterEach(() => cleanup());
Object.assign(globalThis, { TextEncoder, TextDecoder });
vi.mock("server-only", () => ({}));
if (!globalThis.ResizeObserver) {
  globalThis.ResizeObserver = class {
    observe() {} unobserve() {} disconnect() {}
  };
}
