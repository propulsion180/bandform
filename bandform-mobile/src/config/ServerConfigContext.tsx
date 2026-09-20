import React, { createContext, useContext } from "react";

interface ServerConfigValue {
  origin: string;
  updateOrigin: (origin: string) => Promise<void>;
}

export const ServerConfigContext = createContext<ServerConfigValue>({
  origin: "",
  updateOrigin: async () => {},
});

export function useServerConfig() {
  return useContext(ServerConfigContext);
}
