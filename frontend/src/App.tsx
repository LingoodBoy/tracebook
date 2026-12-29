import { RouterProvider } from "react-router";
import { router } from "./router";
import { ConfigProvider } from "antd";
import { theme } from "./common/styles/theme";

export default function App() {
  return (
    <ConfigProvider theme={theme}>
      <RouterProvider router={router} />
    </ConfigProvider>
  );
}
