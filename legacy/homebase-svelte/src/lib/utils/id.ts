export const uid = (): string => crypto.randomUUID().slice(0, 8);
