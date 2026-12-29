import { useUserStore } from "@/iam/store/user";
import { Navigate, Outlet } from "react-router";

export default function RequireAuth() {
  const user = useUserStore((s) => s.user);
  if (!user) {
    return <Navigate to={"/login"} replace></Navigate>;
  }
  return <Outlet></Outlet>;
}
