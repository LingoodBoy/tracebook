import { login } from "@/iam/api/user";
import { useUserStore } from "@/iam/store/user";
import type { LoginRequest } from "@/iam/types/user";
import { LockOutlined, UserOutlined } from "@ant-design/icons";
import {
  Button,
  Checkbox,
  Flex,
  Form,
  Input,
  message,
  type FormInstance,
} from "antd";
import { useState } from "react";
import { useNavigate } from "react-router";

export interface LoginFormValues extends LoginRequest {
  remember: boolean;
}

interface LoginFormProps {
  form: FormInstance<LoginFormValues>;
}

export default function LoginForm({ form }: LoginFormProps) {
  const setAccessToken = useUserStore((state) => state.setAccessToken);
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);

  const onFinish = async (loginFormValues: LoginFormValues) => {
    try {
      setLoading(true);
      const { remember, ...loginRequest } = loginFormValues;
      const tokenResponse = await login(loginRequest);
      setAccessToken(tokenResponse.accessToken, remember);
    } catch {
      return;
    } finally {
      setLoading(false);
    }
    await navigate("/");
    message.success("登录成功");
  };

  return (
    <Form
      name="login"
      initialValues={{ remember: true }}
      style={{ maxWidth: 360 }}
      onFinish={onFinish}
      form={form}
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
        <Flex justify="space-between" align="center">
          <Form.Item name="remember" valuePropName="checked" noStyle>
            <Checkbox>记住登录状态</Checkbox>
          </Form.Item>
        </Flex>
      </Form.Item>

      <Form.Item>
        <Button block type="primary" htmlType="submit" loading={loading}>
          登录
        </Button>
      </Form.Item>
    </Form>
  );
}
