import style from "./style.module.scss";
import logo from "@/common/assets/favicon.svg";
import { Tabs, Form } from "antd";
import type { TabsProps } from "antd";
import LoginForm, { type LoginFormValues } from "./components/LoginForm";
import RegisterForm from "./components/RegisterForm";
import { useState } from "react";
import type { LoginRequest } from "@/iam/types/user";

export default function AuthPage() {
  const [loginForm] = Form.useForm<LoginFormValues>();

  const items: TabsProps["items"] = [
    {
      key: "login",
      label: "登录",
      children: <LoginForm form={loginForm}></LoginForm>,
    },
    {
      key: "register",
      label: "注册",
      children: <RegisterForm onSuccess={handleRegisterSuccess}></RegisterForm>,
    },
  ];

  const [activeKey, setActiveKey] = useState("login");

  function handleRegisterSuccess(loginRequest: LoginRequest) {
    setActiveKey("login");
    loginForm.setFieldsValue(loginRequest);
  }

  return (
    <div className={style.page}>
      <div className={style.brand}>
        <div className={style.logo}>
          <img src={logo} alt="Tracebook"></img>
        </div>
        <div className={style.name}>Tracebook</div>
      </div>
      <h1 className={style.topic}>
        让你和 AI <span className={style.strong}>随时复用团队经验</span>
      </h1>
      {/* <h1 */}
      <div className={style.panel}>
        <Tabs
          activeKey={activeKey}
          items={items}
          onChange={setActiveKey}
          tabBarGutter={0}
          classNames={{
            header: style.tabHeader,
            item: style.tabItem,
          }}
          centered
        />
      </div>
    </div>
  );
}
