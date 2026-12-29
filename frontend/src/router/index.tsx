import AuthPage from "@/iam/pages/AuthPage";
import { createBrowserRouter } from "react-router";
import RequireAuth from "./RequireAuth";
import { useUserStore } from "@/iam/store/user";
import ErrorPage from "@/common/pages/ErrorPage";
import NotFoundPage from "@/common/pages/NotFoundPage";
import Loading from "@/common/components/Loading";
import MainPage from "@/common/pages/MainPage";
import DefaultPage from "@/iam/pages/DefaultPage";

export const router = createBrowserRouter([
  {
    path: "/login",
    element: <AuthPage></AuthPage>,
  },
  {
    element: <RequireAuth />,
    loader: () => useUserStore.getState().initAuth(),
    hydrateFallbackElement: <Loading></Loading>,
    errorElement: <ErrorPage></ErrorPage>,
    children: [
      {
        path: "/",
        element: <MainPage></MainPage>,
        children: [
          {
            index: true,
            element: <DefaultPage></DefaultPage>,
          },
        ],
      },
    ],
  },
  {
    path: "*",
    element: <NotFoundPage></NotFoundPage>,
  },
]);
