import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { studentApi } from '../api/client';

const CartContext = createContext(null);
const CART_KEY = 'grabngo_cart';

export function CartProvider({ children }) {
  const [items, setItems] = useState(() => {
    try {
      const saved = localStorage.getItem(CART_KEY);
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });
  const [validationWarnings, setValidationWarnings] = useState([]);
  const [validForCheckout, setValidForCheckout] = useState(true);
  const [orderAgainMeta, setOrderAgainMeta] = useState(null);

  useEffect(() => {
    localStorage.setItem(CART_KEY, JSON.stringify(items));
  }, [items]);

  const addItem = useCallback((dish) => {
    if (!dish.orderable && dish.availability === 'FINISHED') return;
    setOrderAgainMeta(null);
    setItems((prev) => {
      const existing = prev.find((i) => i.dishId === dish.id);
      if (existing) {
        return prev.map((i) =>
          i.dishId === dish.id ? { ...i, quantity: i.quantity + 1 } : i
        );
      }
      return [
        ...prev,
        {
          dishId: dish.id,
          dailyMenuItemId: dish.dailyMenuItemId || null,
          dishName: dish.name,
          unitPrice: Number(dish.price),
          imageUrl: dish.imageUrl,
          category: dish.category,
          availability: dish.availability,
          quantity: 1,
        },
      ];
    });
  }, []);

  const updateQuantity = useCallback((dishId, delta) => {
    setItems((prev) =>
      prev
        .map((i) => {
          if (i.dishId !== dishId) return i;
          const nextQty = i.quantity + delta;
          return nextQty <= 0 ? null : { ...i, quantity: nextQty };
        })
        .filter(Boolean)
    );
  }, []);

  const removeItem = useCallback((dishId) => {
    setItems((prev) => prev.filter((i) => i.dishId !== dishId));
  }, []);

  const clearCart = useCallback(() => {
    setItems([]);
    setValidationWarnings([]);
    setValidForCheckout(true);
    setOrderAgainMeta(null);
  }, []);

  const loadFromOrderAgain = useCallback((orderAgainResponse) => {
    const mapped = (orderAgainResponse.orderableItems || []).map((item) => ({
      dishId: item.dishId,
      dailyMenuItemId: item.dailyMenuItemId || null,
      dishName: item.dishName,
      unitPrice: Number(item.currentPrice),
      imageUrl: item.imageUrl || null,
      category: item.category,
      availability: item.availability,
      quantity: item.quantity,
    }));
    setItems(mapped);
    setOrderAgainMeta({
      sourceOrderNumber: orderAgainResponse.sourceOrderNumber,
      unavailableItems: orderAgainResponse.unavailableItems || [],
      note: orderAgainResponse.note,
    });
    setValidationWarnings([]);
    setValidForCheckout(mapped.length > 0);
  }, []);

  const syncWithBackend = useCallback(async () => {
    if (items.length === 0) {
      setValidationWarnings([]);
      setValidForCheckout(true);
      return { validForCheckout: false, items: [], errors: [] };
    }
    const res = await studentApi.validateCart(
      items.map((i) => ({
        dishId: i.dishId,
        dailyMenuItemId: i.dailyMenuItemId || null,
        quantity: i.quantity,
      }))
    );
    setItems((prev) =>
      res.items.map((serverItem) => {
        const local = prev.find((p) => p.dishId === serverItem.dishId);
        return {
          dishId: serverItem.dishId,
          dailyMenuItemId: serverItem.dailyMenuItemId || local?.dailyMenuItemId || null,
          dishName: serverItem.dishName,
          unitPrice: Number(serverItem.currentPrice),
          imageUrl: local?.imageUrl,
          category: local?.category,
          availability: serverItem.availability,
          purchasable: serverItem.purchasable,
          warning: serverItem.warning,
          quantity: serverItem.quantity,
          subtotal: Number(serverItem.subtotal),
        };
      })
    );
    setValidationWarnings(res.errors || []);
    setValidForCheckout(res.validForCheckout);
    return res;
  }, [items]);

  const itemCount = items.reduce((sum, i) => sum + i.quantity, 0);
  const totalAmount = items.reduce((sum, i) => sum + Number(i.unitPrice) * i.quantity, 0);

  return (
    <CartContext.Provider
      value={{
        items,
        itemCount,
        totalAmount,
        validationWarnings,
        validForCheckout,
        orderAgainMeta,
        addItem,
        updateQuantity,
        removeItem,
        clearCart,
        loadFromOrderAgain,
        syncWithBackend,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside CartProvider');
  return ctx;
}
