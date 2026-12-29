import { register } from "@/iam/api/user";
import type { LoginRequest, RegisterRequest } from "@/iam/types/user";
import { IdcardOutlined, LockOutlined, UserOutlined } from "@ant-design/icons";
import { Button, Form, Input, message } from "antd";
import { useState } from "react";

interface RegisterFormProps {
  onSuccess: (loginRequest: LoginRequest) => void;
}

export default function RegisterForm({ onSuccess }: RegisterFormProps) {
  const [loading, setLoading] = useState(false);

  const onFinish = async (registerRequest: RegisterRequest) => {
    try {
      setLoading(true);
      await register(registerRequest);
    } catch {
      return;
    } finally {
      setLoading(false);
    }
    const { account, password } = registerRequest;
    onSuccess({ account, password });
    message.success("注册成功，跳转到登录页");
  };

  return (
    <Form<RegisterRequest>
      name="register"
      style={{ maxWidth: 360 }}
      onFinish={onFinish}
    >
      <Form.Item
        name="account"
        rules={[
          {
            required: true,
            whitespace: true,
            min: 3,
            max: 50,
            message: "请输入 3～50 个字符的账号",
          },
        ]}
      >
        <Input prefix={<UserOutlined />} placeholder="账号" size="large" />
      </Form.Item>
      <Form.Item
        name="name"
        rules={[
          {
            required: true,
            whitespace: true,
            min: 3,
            max: 50,
            message: "请输入 3～50 个字符的姓名",
          },
        ]}
      >
        <Input prefix={<IdcardOutlined />} placeholder="姓名" size="large" />
      </Form.Item>
      <Form.Item
        name="password"
        rules={[
          {
            required: true,
            whitespace: true,
            min: 3,
            max: 50,
            message: "请输入 3～50 个字符的密码",
          },
        ]}
      >
        <Input.Password
          prefix={<LockOutlined />}
          type="password"
          placeholder="密码"
          size="large"
          visibilityToggle
        />
      </Form.Item>
      <Form.Item>
        <Button block type="primary" htmlType="submit" loading={loading}>
          注册
        </Button>
      </Form.Item>
    </Form>
  );
}
